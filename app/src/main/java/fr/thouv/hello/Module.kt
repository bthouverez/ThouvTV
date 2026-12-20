package fr.thouv.hello

import android.content.Context

/**
 * Un calcul posé à l'enfant, affiché « [before] [case réponse] [after] ».
 * Ex. « 3 + 7 = [?] » ou, pour un calcul à trous, « [?] − 7 = 3 ».
 * [key] identifie le calcul dans les statistiques, [groups] les cases de la grille
 * « Ce qui est bien su » auxquelles il compte (ex. 3 × 7 compte pour la table de 3 et celle de 7).
 * [solution] est le calcul complet, montré quand la réponse est fausse.
 */
data class Problem(
    val key: String,
    val before: String,
    val after: String,
    val answer: Int,
    val groups: List<Int>,
    val solution: String,
) {
    companion object {
        /** Un calcul « classique », la réponse à la fin : « 3 × 4 = [?] ». */
        fun classic(key: String, text: String, answer: Int, groups: List<Int>) =
            Problem(key, "$text =", "", answer, groups, "$text = $answer")
    }
}

/** Un exercice choisi par les parents dans les réglages. */
enum class Module(
    val id: String,
    val shortName: String,     // nom du bouton dans les réglages
    val title: String,
    val doneMessage: String,   // message quand c'est 10/10
    val gridTitle: String,
    val maxDigits: Int,
) {
    DOUBLES(
        "doubles", "Les doubles 🧮", "Les doubles 🧮", "Parfait ! Tu connais tous tes doubles ! 🏆",
        "Ce qui est bien su", 2,
    ) {
        override fun groupLabel(g: Int) = "$g+$g"
        override fun groups(context: Context) = (1..10).toList()
        override fun problems() = (1..10).map {
            // clé « n » : garde les statistiques enregistrées avant les modules
            Problem.classic("$it", "$it + $it", it * 2, listOf(it))
        }
    },
    MULTIPLICATIONS(
        "multiplications", "Les tables ✖️", "Les tables de multiplication ✖️", "Parfait ! Tu connais tes tables ! 🏆",
        "Les tables bien sues", 3,
    ) {
        override fun groupLabel(g: Int) = "× $g"

        /** Seulement les tables choisies par les parents. */
        override fun groups(context: Context) = Settings.tables(context).sorted()

        override fun problems() = (0..10).flatMap { a ->
            (0..10).map { b -> Problem.classic("x_${a}_$b", "$a × $b", a * b, listOf(a, b).distinct()) }
        }

        /** Les calculs qui font intervenir au moins une des tables choisies (7 × 3 comme 3 × 7). */
        override fun pool(context: Context): List<Problem> {
            val tables = Settings.tables(context)
            return problems().filter { p -> p.groups.any { it in tables } }
        }
    },

    /**
     * Additions et soustractions où tous les nombres (et le résultat) vont de 0 à 25.
     * Plus de la moitié sont « à trous » : il faut trouver un des deux nombres de départ.
     * Cases de la grille : 0 = additions, 1 = soustractions, 2 = additions à trous, 3 = soustractions à trous.
     */
    CALCULS(
        "calculs", "Les calculs ➕➖", "Les petits calculs ➕➖", "Parfait ! Tous tes calculs sont justes ! 🏆",
        "Ce qui est bien su", 2,
    ) {
        private val max = 25

        override fun groupLabel(g: Int) = listOf("3 + 4", "9 − 4", "… + 4", "… − 4")[g]
        override fun groups(context: Context) = listOf(0, 1, 2, 3)

        /** Les opérations « a op b = c » possibles : (a, b, c, est-ce une addition). */
        private fun equations() =
            (0..max).flatMap { a -> (0..max - a).map { b -> Equation(a, b, a + b, true) } } +
                (0..max).flatMap { a -> (0..a).map { b -> Equation(a, b, a - b, false) } }

        override fun problems() = equations().flatMap { e -> Hole.entries.map { e.problem(it) } }

        /**
         * 10 opérations différentes, avec à chaque partie le même dosage (puis mélangé) :
         * 4 classiques « 3 + 4 = … », 4 avec la case au milieu « 1 + … = 7 », 2 avec la case au début « … − 7 = 3 ».
         */
        override fun pick(context: Context, count: Int): List<Problem> {
            val middle = count * 4 / 10
            val first = count * 2 / 10
            val holes = List(count) {
                when {
                    it < middle -> Hole.SECOND
                    it < middle + first -> Hole.FIRST
                    else -> Hole.RESULT
                }
            }
            return equations().shuffled().take(count).zip(holes) { e, hole -> e.problem(hole) }.shuffled()
        }
    };

    /** Où se trouve la case à remplir dans « a op b = c ». */
    private enum class Hole { FIRST, SECOND, RESULT }

    private data class Equation(val a: Int, val b: Int, val c: Int, val plus: Boolean) {
        fun problem(hole: Hole): Problem {
            val op = if (plus) "+" else "−"
            val group = (if (plus) 0 else 1) + (if (hole == Hole.RESULT) 0 else 2)
            val key = "c_${if (plus) "add" else "sub"}_${a}_${b}_${hole.name.lowercase()}"
            val solution = "$a $op $b = $c"
            return when (hole) {
                Hole.RESULT -> Problem(key, "$a $op $b =", "", c, listOf(group), solution)
                Hole.FIRST -> Problem(key, "", "$op $b = $c", a, listOf(group), solution)
                Hole.SECOND -> Problem(key, "$a $op", "= $c", b, listOf(group), solution)
            }
        }
    }

    abstract fun groupLabel(g: Int): String

    /** Les cases de la grille de progrès. */
    abstract fun groups(context: Context): List<Int>

    /** Tous les calculs possibles du module (pour les statistiques). */
    abstract fun problems(): List<Problem>

    /** Les calculs qui peuvent tomber dans une partie, selon les réglages. */
    open fun pool(context: Context) = problems()

    /** Une partie : [count] calculs tous différents, dans un ordre aléatoire. */
    open fun pick(context: Context, count: Int = 10) = pool(context).shuffled().take(count)

    companion object {
        fun byId(id: String?) = entries.firstOrNull { it.id == id } ?: DOUBLES
    }
}

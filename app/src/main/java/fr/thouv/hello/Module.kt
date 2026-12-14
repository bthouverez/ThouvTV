package fr.thouv.hello

/**
 * Un calcul posé à l'enfant.
 * [key] identifie le calcul dans les statistiques, [groups] les cases de la grille
 * « Ce qui est bien su » auxquelles il compte (ex. 3 × 7 compte pour la table de 3 et celle de 7).
 */
data class Problem(val key: String, val text: String, val answer: Int, val groups: List<Int>)

/** Un exercice choisi par les parents dans les réglages. */
enum class Module(
    val id: String,
    val title: String,
    val doneMessage: String,   // message quand c'est 10/10
    val gridTitle: String,
    val groups: List<Int>,     // les cases de la grille de progrès
    val maxDigits: Int,
) {
    DOUBLES(
        "doubles", "Les doubles 🧮", "Parfait ! Tu connais tous tes doubles ! 🏆",
        "Ce qui est bien su", (1..10).toList(), 2,
    ) {
        override fun groupLabel(g: Int) = "$g+$g"
        override fun problems() = (1..10).map {
            // clé « n » : garde les statistiques enregistrées avant les modules
            Problem("$it", "$it + $it", it * 2, listOf(it))
        }
    },
    MULTIPLICATIONS(
        "multiplications", "Les tables de multiplication ✖️", "Parfait ! Tu connais tes tables ! 🏆",
        "Les tables bien sues", (0..10).toList(), 3,
    ) {
        override fun groupLabel(g: Int) = "× $g"
        override fun problems() = (0..10).flatMap { a ->
            (0..10).map { b -> Problem("x_${a}_$b", "$a × $b", a * b, listOf(a, b).distinct()) }
        }
    };

    abstract fun groupLabel(g: Int): String

    /** Tous les calculs possibles du module. */
    abstract fun problems(): List<Problem>

    /** Une partie : [count] calculs tous différents, dans un ordre aléatoire. */
    fun pick(count: Int = 10) = problems().shuffled().take(count)

    companion object {
        fun byId(id: String?) = entries.firstOrNull { it.id == id } ?: DOUBLES
    }
}

package org.plantaludum.mobileapp.core.i18n

/** Consecutive months of a year, from [first] to [last]. [first] is after [last] when the run goes through December. */
data class MonthRun(val first: Int, val last: Int)

/**
 * The runs of consecutive months of [months], numbered from 1 to 12, in the order of the year.
 * December is followed by January, so November to February is one run, placed last since it
 * starts last. A number out of range is ignored.
 */
fun monthRuns(months: Collection<Int>): List<MonthRun> {
    val sorted = months.filter { it in 1..12 }.distinct().sorted()
    if (sorted.isEmpty()) return emptyList()
    val runs = mutableListOf<MonthRun>()
    var first = sorted.first()
    var last = first
    for (month in sorted.drop(1)) {
        if (month != last + 1) {
            runs += MonthRun(first, last)
            first = month
        }
        last = month
    }
    runs += MonthRun(first, last)
    val start = runs.first()
    val end = runs.last()
    if (runs.size > 1 && start.first == 1 && end.last == 12) {
        runs.removeAt(0)
        runs[runs.lastIndex] = MonthRun(end.first, start.last)
    }
    return runs
}

/**
 * A period of the year in words: "May to August", "March to April, September", "November to
 * February". [monthName] names a month, [range] joins the two ends of a run and [list] joins two
 * runs. The first letter is capitalized, since some languages write their months in lowercase.
 * Empty when [months] holds no month.
 */
fun formatMonthPeriod(
    months: Collection<Int>,
    monthName: (Int) -> String,
    range: (first: String, last: String) -> String,
    list: (before: String, after: String) -> String,
): String = monthRuns(months)
    .map { run -> if (run.first == run.last) monthName(run.first) else range(monthName(run.first), monthName(run.last)) }
    .reduceOrNull(list)
    .orEmpty()
    .replaceFirstChar { it.titlecase() }

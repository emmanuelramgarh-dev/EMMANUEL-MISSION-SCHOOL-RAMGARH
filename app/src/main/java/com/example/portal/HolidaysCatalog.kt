package com.example.portal

enum class HolidayCategory {
    HOLIDAY,
    CELEBRATION,
    EXAM_PTM,
    SCHOOL_TIMING_EVENT
}

enum class HolidayFilter(val labelResId: Int) {
    ALL(com.example.R.string.holidays_filter_all),
    HOLIDAYS(com.example.R.string.holidays_filter_holidays),
    CELEBRATIONS(com.example.R.string.holidays_filter_celebrations),
    EXAMS_PTM(com.example.R.string.holidays_filter_exams_ptm),
    TIMINGS(com.example.R.string.holidays_filter_timings)
}

data class SchoolHolidayEvent(
    val serialNo: Int,
    val month: String,
    val dateText: String,
    val dayLabel: String,
    val monthShortLabel: String,
    val title: String,
    val occasion: String,
    val category: HolidayCategory
)

object HolidaysCatalog {

    val sessionTitle = "Session 2026–27"
    val schoolHeading = "Emmanuel Mission School (UPS)"
    val moonFootnote = "* Subject to the appearance of the moon."
    val authorityFootnote =
        "Confirm with Govt. holidays. Above dates & events are for school guide purpose only and may change or be cancelled if school authorities decide."

    val events: List<SchoolHolidayEvent> = listOf(
        // APRIL 2026
        SchoolHolidayEvent(1, "April 2026", "01/04/26", "01", "APR", "School Time", "07:45am to 1:10 pm", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(2, "April 2026", "03/04/26", "03", "APR", "Good Friday", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(3, "April 2026", "11/04/26", "11", "APR", "Mahatma Jyotiba Phule Birth Anniversary", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(4, "April 2026", "14/04/26", "14", "APR", "Ambedkar Jayanti", "Holiday", HolidayCategory.HOLIDAY),

        // MAY 2026
        SchoolHolidayEvent(5, "May 2026", "17/05/26", "17", "MAY", "Summer Vacation (17 May to 21 June)", "Holiday", HolidayCategory.HOLIDAY),

        // JUNE 2026
        SchoolHolidayEvent(6, "June 2026", "22/06/26", "22", "JUN", "School Re-opening", "07:45am to 1:10 pm", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(7, "June 2026", "26/06/26", "26", "JUN", "Mohrram*", "Holiday", HolidayCategory.HOLIDAY),

        // JULY 2026
        SchoolHolidayEvent(8, "July 2026", "11/07/26", "11", "JUL", "Leaders Meeting", "Probably", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(9, "July 2026", "27/07/26", "27", "JUL", "1st Unit Test (27 to 31)", "Holiday", HolidayCategory.EXAM_PTM),

        // AUGUST 2026
        SchoolHolidayEvent(10, "August 2026", "08/08/26", "08", "AUG", "Open Day (Disclosure of Marks) PTM-1", "Time: 09:30 to 10:30 Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(11, "August 2026", "15/08/26", "15", "AUG", "Independence Day", "Celebration", HolidayCategory.CELEBRATION),
        SchoolHolidayEvent(12, "August 2026", "26/08/26", "26", "AUG", "Baravaphat*", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(13, "August 2026", "28/08/26", "28", "AUG", "Raksha Bandhan", "Holiday", HolidayCategory.HOLIDAY),

        // SEPTEMBER 2026
        SchoolHolidayEvent(14, "September 2026", "04/09/26", "04", "SEP", "Janmasthimi", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(15, "September 2026", "05/09/26", "05", "SEP", "Teachers Day (Wish Your Teacher)", "Celebration", HolidayCategory.CELEBRATION),
        SchoolHolidayEvent(16, "September 2026", "14/09/26", "14", "SEP", "Ganesh Chaturthi", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(17, "September 2026", "21/09/26", "21", "SEP", "Ramdev Jayanti", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(18, "September 2026", "29/09/26", "29", "SEP", "2nd Unit Test (29 to 03)", "Probably", HolidayCategory.EXAM_PTM),

        // OCTOBER 2026
        SchoolHolidayEvent(19, "October 2026", "02/10/26", "02", "OCT", "Gandhi Jayanti", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(20, "October 2026", "10/10/26", "10", "OCT", "Open Day (Disclosure of Marks) PTM-2", "Time: 09:30 to 10:30 Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(21, "October 2026", "14/10/26", "14", "OCT", "EMS Founders Day", "Celebration", HolidayCategory.CELEBRATION),
        SchoolHolidayEvent(22, "October 2026", "19/10/26", "19", "OCT", "Durgasthami", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(23, "October 2026", "20/10/26", "20", "OCT", "Vijaya Dashmi & Dassehra", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(24, "October 2026", "23/10/26", "23", "OCT", "Inter School (All EMS) Sports at Kota", "Probably Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(25, "October 2026", "24/10/26", "24", "OCT", "Teacher Seminar at Kota", "Probably Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(26, "October 2026", "26/10/26", "26", "OCT", "Winter School Time", "08:10am to 1:40 pm", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(27, "October 2026", "26/10/26", "26", "OCT", "Half Yearly Exam (26-10-26 to 03-11-26)", "Probably", HolidayCategory.EXAM_PTM),

        // NOVEMBER 2026
        SchoolHolidayEvent(28, "November 2026", "04/11/26", "04", "NOV", "Diwali (04-11-26 to 15-11-26)", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(29, "November 2026", "23/11/26", "23", "NOV", "Open Day (Disclosure of Marks) PTM-3", "Time: 09:30 to 10:30 Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(30, "November 2026", "24/11/26", "24", "NOV", "Guru Nanak Jainthi", "Holiday", HolidayCategory.HOLIDAY),

        // DECEMBER 2026
        SchoolHolidayEvent(31, "December 2026", "12/12/26", "12", "DEC", "Education Picnic", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(32, "December 2026", "21/12/26", "21", "DEC", "School & Class Wise Photo Session (For All Class)", "Probably", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(33, "December 2026", "24/12/26", "24", "DEC", "Christmas", "Celebration", HolidayCategory.CELEBRATION),
        SchoolHolidayEvent(34, "December 2026", "24/12/26", "24", "DEC", "Christmas", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(35, "December 2026", "24/12/26", "24", "DEC", "3rd Unit Test (24 to 30)", "Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(36, "December 2026", "31/12/26", "31", "DEC", "Winter Vacation (31-12-26 to 10-01-27)", "Winter vacation", HolidayCategory.HOLIDAY),

        // JANUARY 2027
        SchoolHolidayEvent(37, "January 2027", "11/01/27", "11", "JAN", "Winter School Time", "09:10am to 2:40 pm", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(38, "January 2027", "14/01/27", "14", "JAN", "Makar Sankranti", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(39, "January 2027", "14/01/27", "14", "JAN", "Open Day (Disclosure of Marks) PTM-4", "Time: 09:30 to 10:30 Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(40, "January 2027", "22/01/27", "22", "JAN", "School Sports (22 to 23)", "Celebration", HolidayCategory.CELEBRATION),
        SchoolHolidayEvent(41, "January 2027", "26/01/27", "26", "JAN", "Republic Day & Annual Day", "Celebration", HolidayCategory.CELEBRATION),

        // FEBRUARY 2027
        SchoolHolidayEvent(42, "February 2027", "13/02/27", "13", "FEB", "Dev Narayan Jayanti", "Holiday", HolidayCategory.HOLIDAY),

        // MARCH 2027
        SchoolHolidayEvent(43, "March 2027", "01/03/27", "01", "MAR", "School Time", "08:20am to 1:40 pm", HolidayCategory.SCHOOL_TIMING_EVENT),
        SchoolHolidayEvent(44, "March 2027", "06/03/27", "06", "MAR", "Mahaveer Jayanthi", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(45, "March 2027", "08/03/27", "08", "MAR", "Annual Exam (08 to 20)", "Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(46, "March 2027", "10/03/27", "10", "MAR", "Ramazan Id-ur-Fitr*", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(47, "March 2027", "20/03/27", "20", "MAR", "Open Day (Disclosure of Marks) PTM-4", "Time: 09:30 to 10:30 Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(48, "March 2027", "22/03/27", "22", "MAR", "Holi & Dhulandi", "Holiday", HolidayCategory.HOLIDAY),
        SchoolHolidayEvent(49, "March 2027", "25/03/27", "25", "MAR", "Result Declaration", "Probably", HolidayCategory.EXAM_PTM),
        SchoolHolidayEvent(50, "March 2027", "26/03/27", "26", "MAR", "Good Friday", "Holiday", HolidayCategory.HOLIDAY)
    )

    fun filterEvents(
        query: String,
        filter: HolidayFilter
    ): List<SchoolHolidayEvent> {
        val trimmedQuery = query.trim()
        return events.filter { event ->
            val matchesFilter = when (filter) {
                HolidayFilter.ALL -> true
                HolidayFilter.HOLIDAYS -> event.category == HolidayCategory.HOLIDAY
                HolidayFilter.CELEBRATIONS -> event.category == HolidayCategory.CELEBRATION
                HolidayFilter.EXAMS_PTM -> event.category == HolidayCategory.EXAM_PTM
                HolidayFilter.TIMINGS -> event.category == HolidayCategory.SCHOOL_TIMING_EVENT
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                event.title.contains(trimmedQuery, ignoreCase = true) ||
                    event.month.contains(trimmedQuery, ignoreCase = true) ||
                    event.dateText.contains(trimmedQuery, ignoreCase = true) ||
                    event.occasion.contains(trimmedQuery, ignoreCase = true)
            }
            matchesFilter && matchesQuery
        }
    }
}

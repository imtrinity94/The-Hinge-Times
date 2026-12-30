package com.imtrinity94.hingetimes.data

import java.time.LocalDate

enum class Sign(val label: String, val dates: String) {
    ARIES("Aries", "21 March to 19 April"),
    TAURUS("Taurus", "20 April to 20 May"),
    GEMINI("Gemini", "21 May to 20 June"),
    CANCER("Cancer", "21 June to 22 July"),
    LEO("Leo", "23 July to 22 August"),
    VIRGO("Virgo", "23 August to 22 September"),
    LIBRA("Libra", "23 September to 22 October"),
    SCORPIO("Scorpio", "23 October to 21 November"),
    SAGITTARIUS("Sagittarius", "22 November to 21 December"),
    CAPRICORN("Capricorn", "22 December to 19 January"),
    AQUARIUS("Aquarius", "20 January to 18 February"),
    PISCES("Pisces", "19 February to 20 March"),
}

data class Reading(val text: String, val luckyPage: Int, val goodHour: String)

/** The stars, written for fun and kept in the app. Every sign gets its own reading, and it changes each day. */
object Horoscope {

    fun reading(sign: Sign, date: LocalDate, pages: Int): Reading {
        val day = date.toEpochDay()
        // The lists have different lengths and each step skips evenly, so no two signs share a line on one day.
        fun <T> pick(list: List<T>, dayStep: Int, signStep: Int): T =
            list[Math.floorMod(day * dayStep + sign.ordinal * signStep, list.size.toLong()).toInt()]
        return Reading(
            text = listOf(pick(OPENERS, 7, 1), pick(MIDDLES, 11, 5), pick(CLOSERS, 13, 3)).joinToString(" "),
            luckyPage = 1 + Math.floorMod(day * 17 + sign.ordinal * 5, pages.coerceIn(1, 40).toLong()).toInt(),
            goodHour = pick(HOURS, 5, 7),
        )
    }

    internal val OPENERS = listOf(
        "A quiet start is a good start today.",
        "The morning is slower than you would like, and better for it.",
        "Something you lost turns up in the first place you looked.",
        "Today rewards the person who reads to the end.",
        "You wake with one good idea. Write it down before breakfast.",
        "Plans change by noon, and the new plan is kinder.",
        "An old song will follow you around all day. Let it.",
        "The day has more room in it than your calendar admits.",
        "You are right about the small thing. Say it once and move on.",
        "A door you thought was locked only needed a push.",
        "Good news arrives in a dull envelope.",
        "Your patience is about to look like cleverness.",
        "The queue you pick will be the fast one, for once.",
        "Today is for finishing, not for starting.",
        "A stranger will hold a door at exactly the right moment.",
        "The weather in your head clears sooner than the weather outside.",
        "You have been carrying a question. Put it on the table.",
        "Expect a compliment in a place you were not looking for one.",
        "The day begins in the middle, so do not worry about the beginning.",
        "An ordinary errand turns into the best part of the day.",
        "Somebody remembers a kindness you have forgotten.",
        "Your pockets hold the answer, or at least a useful receipt.",
        "Half the noise today is not meant for you.",
        "You will be early for something, and enjoy it.",
        "A slow reply is not a no.",
        "The first page of today is plain. The second is worth staying for.",
        "You are owed a good cup of tea, and today you collect.",
        "A small repair makes a large difference.",
        "Today asks for comfortable shoes and an open mind.",
        "The map is a little wrong, and the walk is a little better.",
    )

    internal val MIDDLES = listOf(
        "Finish the small thing you have been stepping around, and the bigger one will look half its size.",
        "Leave ten minutes between one thing and the next; something useful lives there.",
        "Someone will ask for your advice; give the short version.",
        "Reply to the message you keep marking as unread.",
        "Take the longer way home if the light is good.",
        "Say yes to the second invitation, not the first.",
        "Clear one shelf, and the rest of the room will follow.",
        "Trust the list, but not the order it is in.",
        "A friend is waiting for you to call first.",
        "Spend a little on something that will last a long time.",
        "Let someone else choose the film tonight.",
        "What looks like a delay is only the day catching its breath.",
        "Ask the obvious question; the whole room is wondering too.",
        "The best idea today comes while your hands are busy.",
        "Lend the book, and write your name in it.",
        "There is a shortcut, and it is to begin.",
        "Eat lunch away from your screen, at least once this week.",
        "Do not argue with anyone who has not had breakfast.",
        "Keep the receipt, and keep your sense of humour.",
        "Let the phone ring once more than usual before you answer.",
        "A plan made on paper will survive the afternoon.",
        "Try the thing on the menu you cannot pronounce.",
        "Somebody younger than you is right about this one.",
        "Open a window, then open the difficult letter.",
        "You can put it down now; it will still be there tomorrow.",
        "Two people will tell you the same story. Enjoy it twice.",
        "Water the plants, and then yourself.",
        "The answer is shorter than the meeting about it.",
        "Give the old idea one more look in daylight.",
        "Fold the paper, unfold it, and look again.",
        "Tidy your desk, and you will find what the day is about.",
    )

    internal val CLOSERS = listOf(
        "The evening is yours.",
        "Sleep will sort out the rest.",
        "Somebody will be glad you came.",
        "Dessert is not out of the question.",
        "By tonight it will make a good story.",
        "Keep a pen close.",
        "Take the credit when it is offered.",
        "Leave the last word to someone who needs it.",
        "It will be worth the washing up.",
        "Wear the good shirt; there is no better day coming for it.",
        "Look up at least once after dark.",
        "The rest can wait for Monday, whatever day it is.",
        "You will laugh at something before supper.",
        "Go to bed one chapter early.",
        "An umbrella would not hurt.",
        "Nobody noticed the mistake but you.",
        "Bring a spare for a friend.",
        "Good company is nearer than you think.",
        "Let tomorrow bring its own luggage.",
        "It ends better than it began.",
        "Say thank you, and mean the whole of it.",
        "There will be cake, or something very like it.",
        "Read one more page than you planned.",
        "The right word arrives late, but it arrives.",
        "Keep the evening free of screens, apart from this one.",
        "Your turn is next.",
        "A walk will settle it.",
        "Count it as a win.",
        "All in all, a day to keep.",
    )

    internal val HOURS = listOf(
        "after tea", "before nine", "just past noon", "at dusk", "between trains", "after the dishes", "mid-morning",
        "a little after four", "the last hour of light", "before anyone is up", "right after lunch", "half past six",
        "when the kettle boils", "ten to five", "after the news", "early evening", "at first light", "around eleven",
        "once the street is quiet",
    )
}

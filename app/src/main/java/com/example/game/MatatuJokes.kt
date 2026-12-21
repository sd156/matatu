package com.example.game

import com.example.model.PlayingCard
import kotlin.random.Random

object MatatuJokes {

    private val penaltyLines = listOf(
        "Kampala traffic jam—pick them up!",
        "Matatu doesn't forgive! Grab your cards.",
        "Next stop: the draw deck!",
        "Sorry boss, house tax applies today!"
    )

    private val jokerLines = listOf(
        "Joker on the table! Someone call the referee!",
        "Whoa—bringing a Joker to a friendly game!",
        "Laugh now, draw later! Joker unleashed!"
    )

    private val shieldLines = listOf(
        "A♠ says: not today, chief!",
        "Blocked faster than a shortcut off Jinja Road!",
        "Ultimate shield! Send that penalty packing."
    )

    private val skipLines = listOf(
        "Blink and you lost your turn!",
        "Express stage—no stopping at your seat!",
        "Jump! Back to the front of the line!"
    )

    private val cutLines = listOf(
        "Moment of truth—drop your cards!",
        "Chop chop! Let's see who's carrying bricks!",
        "Cut called! Pray you aren't holding A♠!"
    )

    private val winJokes = listOf(
        "Why did the Ace visit Kampala? Too many suit changes!",
        "Why don't Matatu players hide under tables? Because the 7 always cuts them out!",
        "What's a Matatu card's favorite snack? A stacked Rolex!",
        "Holding A♠ during a cut is like boarding the wrong taxi at rush hour!",
        "I tried shuffling with one hand—now the deck owns the sofa.",
        "My strategy is simple: play a 2, smile politely, and run!"
    )

    fun penaltyJoke(card: PlayingCard, random: Random = Random.Default): String =
        if (card.isJoker) jokerLines[random.nextInt(jokerLines.size)]
        else penaltyLines[random.nextInt(penaltyLines.size)]

    fun shieldJoke(random: Random = Random.Default): String =
        shieldLines[random.nextInt(shieldLines.size)]

    fun skipJoke(random: Random = Random.Default): String =
        skipLines[random.nextInt(skipLines.size)]

    fun cutJoke(random: Random = Random.Default): String =
        cutLines[random.nextInt(cutLines.size)]

    fun randomJoke(random: Random = Random.Default): String =
        winJokes[random.nextInt(winJokes.size)]
}

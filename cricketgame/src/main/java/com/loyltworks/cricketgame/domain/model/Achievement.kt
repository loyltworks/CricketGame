package com.loyltworks.cricketgame.domain.model

enum class Achievement(val id: String, val title: String, val description: String) {
    FIRST_BLOOD("first_blood", "First Blood", "Win your first chase"),
    BOUNDARY_KING("boundary_king", "Boundary King", "Hit 25 fours in total"),
    SIX_MACHINE("six_machine", "Six Machine", "Hit 20 sixes in total"),
    MR_CONSISTENT("mr_consistent", "Mr. Consistent", "Win 5 matches in a row"),
    FINISHER("finisher", "Finisher", "Win on the last ball"),
    UNTOUCHABLE("untouchable", "Untouchable", "Win without losing a wicket"),
    COMEBACK_KING("comeback_king", "Comeback King", "Score 12 runs from the last 2 balls"),
    WORLD_CHAMPION("world_champion", "World Champion", "Complete all 10 tiers"),
}

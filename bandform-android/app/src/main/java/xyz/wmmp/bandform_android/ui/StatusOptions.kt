package xyz.wmmp.bandform_android.ui

import xyz.wmmp.bandform.type.UserStatus

/** Mirrors the web's constants/userStatus.ts labels. */
data class StatusOption(val value: UserStatus, val label: String, val description: String)

object StatusOptions {
    val notInBand = listOf(
        StatusOption(
            UserStatus.NOBANDRAND, "Auto-match me",
            "You can be automatically placed into a new band by the band randomizer — no approval needed each time.",
        ),
        StatusOption(
            UserStatus.NOBANDSEL, "Let me choose",
            "You'll only join a band by sending or accepting a request or invite yourself.",
        ),
    )

    val inBand = listOf(
        StatusOption(
            UserStatus.BAND, "Not looking",
            "You're set on your current band and don't want to be matched elsewhere.",
        ),
        StatusOption(
            UserStatus.BANDRAND, "Auto-match me",
            "You can be automatically placed into another band by the randomizer.",
        ),
        StatusOption(
            UserStatus.BANDSEL, "Let me choose",
            "You're open to joining another band, but only via a request or invite you approve.",
        ),
    )

    fun labelFor(status: UserStatus): String =
        (notInBand + inBand).firstOrNull { it.value == status }?.label ?: status.rawValue
}

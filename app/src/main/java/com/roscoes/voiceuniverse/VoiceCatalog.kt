package com.roscoes.voiceuniverse

data class NamedVoiceProfile(
    val name: String,
    val group: String,
    val note: String = "Authorized voice model required"
)

/**
 * User-requested voice roster. Names are catalog entries only; they do not
 * contain, imitate, or synthesize a real person's voice. A model can be enabled
 * only when the user supplies a model they are authorized to use.
 */
object VoiceCatalog {
    val profiles = listOf(
        NamedVoiceProfile("Morgan Freeman", "Actors / Narrators"),
        NamedVoiceProfile("Johnny Depp", "Actors"),
        NamedVoiceProfile("Eddie Murphy", "Actors / Comedy"),
        NamedVoiceProfile("Dave Chappelle", "Comedy"),
        NamedVoiceProfile("Kevin Hart", "Comedy"),
        NamedVoiceProfile("Katt Williams", "Comedy"),
        NamedVoiceProfile("Steve Harvey", "Comedy / Hosts"),
        NamedVoiceProfile("Sean Paul", "Music"),
        NamedVoiceProfile("Yo Gotti", "Music"),
        NamedVoiceProfile("Young Dolph", "Music"),
        NamedVoiceProfile("Ludacris", "Music"),
        NamedVoiceProfile("Fabolous", "Music"),
        NamedVoiceProfile("Maino", "Music"),
        NamedVoiceProfile("Dave East", "Music"),
        NamedVoiceProfile("Jadakiss", "Music"),
        NamedVoiceProfile("Fat Joe", "Music"),
        NamedVoiceProfile("Joe Budden", "Music / Podcasts"),
        NamedVoiceProfile("Ish", "Podcasts"),
        NamedVoiceProfile("Ice", "Podcasts"),
        NamedVoiceProfile("Queens Flip", "Podcasts"),
        NamedVoiceProfile("Wiz Khalifa", "Music"),
        NamedVoiceProfile("Cheech Marin", "Actors / Comedy"),
        NamedVoiceProfile("Tommy Chong", "Actors / Comedy"),
        NamedVoiceProfile("50 Cent", "Music / Actors"),
        NamedVoiceProfile("Puff Daddy", "Music"),
        NamedVoiceProfile("Nas", "Music"),
        NamedVoiceProfile("Jay-Z", "Music"),
        NamedVoiceProfile("DMX", "Music"),
        NamedVoiceProfile("Prince", "Music"),
        NamedVoiceProfile("Ron Isley", "Music"),
        NamedVoiceProfile("Michael Jackson", "Music"),
        NamedVoiceProfile("Beyoncé", "Music"),
        NamedVoiceProfile("Kanye West", "Music"),
        NamedVoiceProfile("Travis Scott", "Music"),
        NamedVoiceProfile("Lil Durk", "Music"),
        NamedVoiceProfile("Chief Keef", "Music"),
        NamedVoiceProfile("Kodak Black", "Music"),
        NamedVoiceProfile("NBA YoungBoy", "Music"),
        NamedVoiceProfile("Don Toliver", "Music"),
        NamedVoiceProfile("Post Malone", "Music"),
        NamedVoiceProfile("Summer Walker", "Music"),
        NamedVoiceProfile("Dess Dior", "Music"),
        NamedVoiceProfile("DDG", "Music / Creators"),
        NamedVoiceProfile("Amber Rose", "Media"),
        NamedVoiceProfile("Elon Musk", "Public Figures"),
        NamedVoiceProfile("Donald Trump", "Public Figures"),
        NamedVoiceProfile("Druski", "Comedy / Creators"),
        NamedVoiceProfile("Duke Dennis", "Creators"),
        NamedVoiceProfile("Kai Cenat", "Creators"),
        NamedVoiceProfile("Jerika Owens", "Pour Minds", "Already listed at #99; do not duplicate"),
        NamedVoiceProfile("Lex", "Pour Minds"),
        NamedVoiceProfile("Drea", "Pour Minds"),
        NamedVoiceProfile("Ruth Langmore", "Fictional Characters"),
        NamedVoiceProfile("Vincent (Thriller)", "Fictional Characters"),
        NamedVoiceProfile("Shaggy", "Fictional Characters"),
        NamedVoiceProfile("Scooby-Doo", "Fictional Characters"),
        NamedVoiceProfile("The 48 Laws of Power narrator", "Narrators"),
        NamedVoiceProfile("Grove Hero", "Music / Creators")
    )
}

package app.callgate

import android.content.Context

object Prefs {
    const val MODE_BLOCK = "block"   // decline only people on the list
    const val MODE_ALLOW = "allow"   // decline everyone except people on the list

    private fun sp(c: Context) = c.getSharedPreferences("callgate", Context.MODE_PRIVATE)

    fun enabled(c: Context) = sp(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("enabled", v).apply()

    fun mode(c: Context) = sp(c).getString("mode", MODE_BLOCK) ?: MODE_BLOCK
    fun setMode(c: Context, m: String) = sp(c).edit().putString("mode", m).apply()

    fun names(c: Context): List<String> =
        (sp(c).getStringSet("names", emptySet()) ?: emptySet()).sortedBy { it.lowercase() }

    fun addName(c: Context, name: String) {
        val set = HashSet(sp(c).getStringSet("names", emptySet()) ?: emptySet())
        set.add(name.trim())
        sp(c).edit().putStringSet("names", set).apply()
    }

    fun removeName(c: Context, name: String) {
        val set = HashSet(sp(c).getStringSet("names", emptySet()) ?: emptySet())
        set.remove(name)
        sp(c).edit().putStringSet("names", set).apply()
    }

    private fun norm(s: String) = s.trim().lowercase()

    fun shouldDecline(c: Context, caller: String): Boolean {
        val listed = names(c).any { norm(it) == norm(caller) }
        return if (mode(c) == MODE_BLOCK) listed else !listed
    }
}

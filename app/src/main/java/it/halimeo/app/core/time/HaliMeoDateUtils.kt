package it.halimeo.app.core.time

internal fun parseHaliMeoDate(value: String): java.time.LocalDate? {
    val trimmed = value.trim()
    return runCatching { java.time.LocalDate.parse(trimmed, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        ?: runCatching { java.time.LocalDate.parse(trimmed, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy")) }.getOrNull()
        ?: runCatching { java.time.LocalDate.parse(trimmed, java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")) }.getOrNull()
}
internal data class HaliMeoSpecialDate(val label: String, val date: String)
internal fun readHaliMeoSpecialDates(prefs: android.content.SharedPreferences): List<HaliMeoSpecialDate> {
    val raw = prefs.getString("special_dates_json", null)
    if (!raw.isNullOrBlank()) return runCatching { val a = org.json.JSONArray(raw); (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { o -> val l=o.optString("label").trim(); val d=o.optString("date").trim(); if(l.isNotBlank() && parseHaliMeoDate(d)!=null) HaliMeoSpecialDate(l,d) else null } } }.getOrDefault(emptyList())
    val l=prefs.getString("special_date_label", "").orEmpty(); val d=prefs.getString("special_date", "").orEmpty()
    return if(l.isNotBlank() && parseHaliMeoDate(d)!=null) listOf(HaliMeoSpecialDate(l,d)) else emptyList()
}
internal fun saveHaliMeoSpecialDates(prefs: android.content.SharedPreferences, dates: List<HaliMeoSpecialDate>) { val a=org.json.JSONArray(); dates.forEach { a.put(org.json.JSONObject().put("label",it.label).put("date",it.date)) }; prefs.edit().putString("special_dates_json",a.toString()).apply() }
internal fun displayHaliMeoDate(value: String): String {
    val date = runCatching { java.time.LocalDate.parse(value) }.getOrNull() ?: return value
    return date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy"))
}

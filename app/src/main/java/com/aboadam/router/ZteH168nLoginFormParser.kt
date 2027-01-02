package com.aboadam.router

/** Parsed HTML form metadata. Values are kept in memory only for the active login attempt. */
internal data class ZteLoginForm(
    val action: String,
    val method: String,
    val usernameField: String?,
    val passwordField: String,
    val hiddenFields: Map<String, String>,
    val hasChallenge: Boolean,
    val exactH168n: Boolean
)

/** Pure parser for the small, static HTML subset supported by the native H168N login flow. */
internal object ZteH168nLoginFormParser {
    fun parseLoginForm(html: String, exact: Boolean): ZteLoginForm? {
        val forms = Regex("(?is)<form\\b([^>]*)>(.*?)</form>").findAll(html)
        for (match in forms) {
            val attrs = match.groupValues[1]
            val contents = match.groupValues[2]
            val inputs = Regex("(?is)<input\\b([^>]*)>").findAll(contents).map { it.groupValues[1] }.toList()
            val password = inputs.firstOrNull {
                !isDisabled(it) && !isReadOnly(it) && attr(it, "type").equals("password", true)
            } ?: continue
            val passwordName = attr(password, "name")?.takeIf { it.isNotBlank() } ?: continue
            val visibleTextInputs = inputs.filter {
                val type = attr(it, "type").orEmpty().lowercase()
                !isDisabled(it) && !isReadOnly(it) && (type == "text" || type == "email")
            }
            val username = (visibleTextInputs.firstOrNull {
                val name = attr(it, "name").orEmpty().lowercase()
                name.contains("user") || name.contains("login") || name.contains("account")
            } ?: visibleTextInputs.firstOrNull {
                val name = attr(it, "name").orEmpty().lowercase()
                !name.contains("captcha") && !name.contains("verify") && !name.contains("validate") &&
                    !name.contains("token") && !name.contains("code")
            })?.let { attr(it, "name")?.takeIf(String::isNotBlank) }
            val hasChallenge = inputs.any { input ->
                val name = attr(input, "name").orEmpty().lowercase()
                name.contains("captcha") || name.contains("validate") || name.contains("verify") || name.contains("checkcode")
            } || Regex("(?i)captcha|verify[_ -]?code|check[_ -]?code|validation code|verification code")
                .containsMatchIn(contents)
            val hidden = linkedMapOf<String, String>()
            inputs.forEach { input ->
                val type = attr(input, "type").orEmpty().lowercase()
                if (!isDisabled(input) && (type == "hidden" || type == "submit")) {
                    val name = attr(input, "name")
                    if (!name.isNullOrBlank()) hidden[name] = attr(input, "value").orEmpty()
                }
            }
            Regex("(?is)<button\\b([^>]*)>(.*?)</button>").findAll(contents).forEach { button ->
                val buttonAttrs = button.groupValues[1]
                val buttonType = attr(buttonAttrs, "type").orEmpty().lowercase()
                if (isDisabled(buttonAttrs) || buttonType == "button" || buttonType == "reset") return@forEach
                val name = attr(buttonAttrs, "name")
                if (!name.isNullOrBlank()) {
                    val value = attr(buttonAttrs, "value") ?: button.groupValues[2].replace(Regex("<[^>]+>"), "").trim()
                    hidden[name] = value
                }
            }
            val declaredMethod = attr(attrs, "method")?.uppercase()
            val method = declaredMethod?.takeIf { it == "GET" || it == "POST" } ?: "GET"
            return ZteLoginForm(
                action = attr(attrs, "action") ?: "/",
                method = method,
                usernameField = username,
                passwordField = passwordName,
                hiddenFields = hidden,
                hasChallenge = hasChallenge,
                exactH168n = exact
            )
        }
        return null
    }

    fun hasDocumentChallenge(html: String): Boolean {
        val markers = Regex("(?i)captcha|check[_-]?code|validate[_-]?code|verify[_-]?code|security[_-]?code|verification code")
        if (markers.containsMatchIn(html)) return true
        val challengeResource = Regex(
            """(?is)<(?:img|iframe|script|input)\\b[^>]*(?:src|id|name|class)\\s*=\\s*["'][^"']*(?:captcha|checkcode|validatecode|verifycode|securitycode)[^"']*["']"""
        )
        return challengeResource.containsMatchIn(html)
    }

    private fun attr(raw: String, name: String): String? {
        val match = Regex("(?is)\\b$name\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))").find(raw)
        return match?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }
    }

    private fun isDisabled(raw: String): Boolean =
        Regex("(?i)(?:^|\\s)disabled(?:\\s|=|$)").containsMatchIn(raw)

    private fun isReadOnly(raw: String): Boolean =
        Regex("(?i)(?:^|\\s)readonly(?:\\s|=|$)").containsMatchIn(raw)
}

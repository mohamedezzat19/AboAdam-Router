package com.aboadam.router

import org.junit.Assert.*
import org.junit.Test

class ZteH168nLoginFormParserTest {
    private fun parse(body: String) = ZteH168nLoginFormParser.parseLoginForm(body, true)
    private fun form(inner: String, attrs: String = "method='post' action='/login'") =
        "<html><form $attrs>$inner</form></html>"

    @Test fun discoversUsernameAndPassword() {
        val p = parse(form("<input name='username' type='text'><input name='password' type='password'>"))!!
        assertEquals("username", p.usernameField); assertEquals("password", p.passwordField)
    }
    @Test fun discoversPasswordOnlyForm() {
        val p = parse(form("<input type='password' name='p'>"))!!
        assertNull(p.usernameField); assertEquals("p", p.passwordField)
    }
    @Test fun defaultsMissingMethodToGet() { assertEquals("GET", parse(form("<input name='p' type='password'>", "action='/login'"))!!.method) }
    @Test fun rejectsUnknownMethodByTreatingAsGet() { assertEquals("GET", parse(form("<input name='p' type='password'>", "method='patch'"))!!.method) }
    @Test fun acceptsPostCaseInsensitively() { assertEquals("POST", parse(form("<input name='p' type='password'>", "method='PoSt'"))!!.method) }
    @Test fun keepsFormAction() { assertEquals("/auth", parse(form("<input name='p' type='password'>", "method='post' action='/auth'"))!!.action) }
    @Test fun defaultsMissingActionToRoot() { assertEquals("/", parse(form("<input name='p' type='password'>", "method='post'"))!!.action) }
    @Test fun ignoresDisabledPasswordInput() { assertNull(parse(form("<input name='p' type='password' disabled><input name='q' type='text'>"))) }
    @Test fun ignoresReadonlyPasswordInput() { assertNull(parse(form("<input name='p' type='password' readonly>"))) }
    @Test fun skipsDisabledUsernameInput() {
        assertNull(parse(form("<input name='username' type='text' disabled><input name='p' type='password'>"))!!.usernameField)
    }
    @Test fun skipsReadonlyUsernameInput() {
        assertNull(parse(form("<input name='username' type='text' readonly><input name='p' type='password'>"))!!.usernameField)
    }
    @Test fun acceptsEmailAsUsername() {
        assertEquals("email", parse(form("<input name='email' type='email'><input name='p' type='password'>"))!!.usernameField)
    }
    @Test fun skipsCaptchaTextFieldWhenChoosingUsername() {
        assertNull(parse(form("<input name='captcha' type='text'><input name='p' type='password'>"))!!.usernameField)
    }
    @Test fun detectsCaptchaByInputName() {
        assertTrue(parse(form("<input name='p' type='password'><input name='captcha_code' type='text'>"))!!.hasChallenge)
    }
    @Test fun detectsVerificationText() {
        assertTrue(parse(form("<input name='p' type='password'>Verification code"))!!.hasChallenge)
    }
    @Test fun detectsChallengeImageOutsideForm() {
        assertTrue(ZteH168nLoginFormParser.hasDocumentChallenge("<img class='captcha-image' src='/v.jpg'>"))
    }
    @Test fun detectsSecurityCodeResource() {
        assertTrue(ZteH168nLoginFormParser.hasDocumentChallenge("<script id='securitycode'></script>"))
    }
    @Test fun doesNotFlagOrdinaryDocument() {
        assertFalse(ZteH168nLoginFormParser.hasDocumentChallenge("<html><title>Router login</title></html>"))
    }
    @Test fun parsesHiddenToken() {
        assertEquals("abc123", parse(form("<input name='token' type='hidden' value='abc123'><input name='p' type='password'>"))!!.hiddenFields["token"])
    }
    @Test fun ignoresDisabledHiddenToken() {
        assertFalse(parse(form("<input name='token' type='hidden' value='abc' disabled><input name='p' type='password'>"))!!.hiddenFields.containsKey("token"))
    }
    @Test fun parsesSubmitInputValue() {
        assertEquals("login", parse(form("<input name='p' type='password'><input type='submit' name='submit' value='login'>"))!!.hiddenFields["submit"])
    }
    @Test fun ignoresDisabledSubmitInput() {
        assertFalse(parse(form("<input name='p' type='password'><input type='submit' name='submit' value='login' disabled>"))!!.hiddenFields.containsKey("submit"))
    }
    @Test fun includesSubmitButtonValue() {
        assertEquals("go", parse(form("<input name='p' type='password'><button type='submit' name='action' value='go'>Login</button>"))!!.hiddenFields["action"])
    }
    @Test fun ignoresDisabledSubmitButton() {
        assertFalse(parse(form("<input name='p' type='password'><button name='action' value='go' disabled>Login</button>"))!!.hiddenFields.containsKey("action"))
    }
    @Test fun ignoresButtonTypeButton() {
        assertFalse(parse(form("<input name='p' type='password'><button type='button' name='action' value='x'>Open</button>"))!!.hiddenFields.containsKey("action"))
    }
    @Test fun ignoresButtonTypeReset() {
        assertFalse(parse(form("<input name='p' type='password'><button type='reset' name='action' value='x'>Reset</button>"))!!.hiddenFields.containsKey("action"))
    }
    @Test fun buttonTextIsFallbackValue() {
        assertEquals("Sign in", parse(form("<input name='p' type='password'><button name='action'>Sign in</button>"))!!.hiddenFields["action"])
    }
    @Test fun skipsPasswordInputWithoutName() {
        assertNull(parse(form("<input type='password'><input name='user' type='text'>")))
    }
    @Test fun skipsFormWithoutPassword() { assertNull(parse(form("<input name='user' type='text'>"))) }
    @Test fun selectsFirstUsableFormWhenEarlierFormHasNoPassword() {
        val html = "<form><input name='q' type='text'></form>" + form("<input name='p' type='password'>")
        assertEquals("p", parse(html)!!.passwordField)
    }
    @Test fun preservesExactModelFlag() {
        assertFalse(ZteH168nLoginFormParser.parseLoginForm(form("<input name='p' type='password'>"), false)!!.exactH168n)
    }
    @Test fun acceptsUnquotedAttributes() {
        val p = parse(form("<input type=password name=p><input type=text name=username>"))!!
        assertEquals("username", p.usernameField); assertEquals("p", p.passwordField)
    }
    @Test fun acceptsSingleAndDoubleQuotedAttributes() {
        val p = parse(form("<input type=\"text\" name=\"username\"><input type='password' name='p'>"))!!
        assertEquals("username", p.usernameField)
    }
    @Test fun rejectsIdenticalCredentialParameterNamesAtSessionBoundary() {
        val p = parse(form("<input type='text' name='same'><input type='password' name='same'>"))!!
        assertEquals(p.usernameField, p.passwordField)
    }
}

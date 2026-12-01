package io.github.kfirs.notificationstogrokbot

import io.github.kfirs.notificationstogrokbot.filter.Category
import io.github.kfirs.notificationstogrokbot.filter.ContactBook
import io.github.kfirs.notificationstogrokbot.filter.Deduper
import io.github.kfirs.notificationstogrokbot.filter.FilterEngine
import io.github.kfirs.notificationstogrokbot.filter.HoldReason
import io.github.kfirs.notificationstogrokbot.filter.Incoming
import io.github.kfirs.notificationstogrokbot.filter.MonitorSettings
import io.github.kfirs.notificationstogrokbot.filter.Phone
import io.github.kfirs.notificationstogrokbot.filter.QuietMode
import io.github.kfirs.notificationstogrokbot.filter.SavedContact
import io.github.kfirs.notificationstogrokbot.filter.Source
import io.github.kfirs.notificationstogrokbot.filter.TriMode
import io.github.kfirs.notificationstogrokbot.filter.WaChatMode
import io.github.kfirs.notificationstogrokbot.filter.WaKind
import io.github.kfirs.notificationstogrokbot.filter.WHATSAPP_BUSINESS_PACKAGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterEngineTest {
    private val engine = FilterEngine()
    private val noon = 12 * 60

    @Test
    fun defaultWebhookUrlIsEmpty() {
        assertEquals("", MonitorSettings().webhookUrl)
    }

    @Test
    fun defaultsForwardEverything() {
        val book = ContactBook(canRead = true)
        val samples = listOf(
            sms("0501112233", "hello"),
            sms("0501112233", "see https://example.com/a"),
            sms("MyBank", "your code"),
            sms("12345", "delivery"),
            sms("0501112233", "invoice please"),
        )
        samples.forEach { message ->
            val decision = engine.evaluate(message, MonitorSettings(), book, 23 * 60)
            assertTrue(message.text, decision.forward)
            assertEquals(null, decision.reason)
        }
    }

    @Test
    fun unknownIsLabeledButNotHeldUntilEnabled() {
        val decision = engine.evaluate(sms("0501112233"), MonitorSettings(), ContactBook(canRead = true), noon)
        assertTrue(decision.forward)
        assertTrue(Category.UNKNOWN in decision.categories)
    }

    @Test
    fun unknownExcludeDropsOnlyUnknown() {
        val book = bookOf("0509998877")
        val settings = MonitorSettings(unknownMode = TriMode.EXCLUDE)
        assertFalse(engine.evaluate(sms("0501112233"), settings, book, noon).forward)
        assertTrue(engine.evaluate(sms("0509998877"), settings, book, noon).forward)
    }

    @Test
    fun unknownOnlyKeepsUnknown() {
        val book = bookOf("0509998877")
        val settings = MonitorSettings(unknownMode = TriMode.ONLY)
        assertTrue(engine.evaluate(sms("0501112233"), settings, book, noon).forward)
        val known = engine.evaluate(sms("+972509998877"), settings, book, noon)
        assertFalse(known.forward)
        assertEquals(HoldReason.NOT_UNKNOWN, known.reason)
    }

    @Test
    fun unknownFailsOpenWithoutContactsPermission() {
        val settings = MonitorSettings(unknownMode = TriMode.EXCLUDE)
        val decision = engine.evaluate(sms("0501112233"), settings, ContactBook(canRead = false), noon)
        assertTrue(decision.forward)
        assertFalse(Category.UNKNOWN in decision.categories)
    }

    @Test
    fun businessListOverridesUnknownClassification() {
        val settings = MonitorSettings(
            businessEntries = listOf(SavedContact(name = "Acme", numbers = listOf("0507776655"))),
        )
        val decision = engine.evaluate(
            sms("0507776655", "pay at https://pay.example/now"),
            settings,
            ContactBook(canRead = true),
            noon,
        )
        assertTrue(decision.forward)
        assertTrue(Category.BUSINESS in decision.categories)
        assertFalse(Category.UNKNOWN in decision.categories)
        assertTrue(Category.LINK in decision.categories)
    }

    @Test
    fun businessListIsNotDroppedByUnknownExclude() {
        val settings = MonitorSettings(
            unknownMode = TriMode.EXCLUDE,
            businessEntries = listOf(SavedContact(name = "Acme", numbers = listOf("+972507776655"))),
        )
        assertTrue(engine.evaluate(sms("0507776655"), settings, ContactBook(canRead = true), noon).forward)
    }

    @Test
    fun letterSenderIdsAreBusinessNotUnknown() {
        val decision = engine.evaluate(
            sms("MyBank"),
            MonitorSettings(unknownMode = TriMode.EXCLUDE),
            ContactBook(canRead = true),
            noon,
        )
        assertTrue(decision.forward)
        assertTrue(Category.BUSINESS in decision.categories)
        assertFalse(Category.UNKNOWN in decision.categories)
    }

    @Test
    fun alphanumericAndShortCodesAreBusiness() {
        val book = ContactBook(canRead = true)
        assertTrue(Category.BUSINESS in engine.evaluate(sms("MyBank"), MonitorSettings(), book, noon).categories)
        assertTrue(Category.BUSINESS in engine.evaluate(sms("12345"), MonitorSettings(), book, noon).categories)
        assertFalse(Category.BUSINESS in engine.evaluate(sms("0501234567"), MonitorSettings(), book, noon).categories)
        assertTrue(Phone.isShortCode("123456"))
        assertFalse(Phone.isShortCode("0501234567"))
        assertTrue(Phone.same("+972501234567", "0501234567"))
        assertFalse(Phone.same("12345", "0501234567"))
    }

    @Test
    fun whatsappBusinessPackageIsBusiness() {
        val message = wa(title = "Dana", text = "hi", pkg = WHATSAPP_BUSINESS_PACKAGE, kind = WaKind.DIRECT)
        val decision = engine.evaluate(message, MonitorSettings(), ContactBook(canRead = true), noon)
        assertTrue(Category.BUSINESS in decision.categories)
        assertTrue(decision.forward)
    }

    @Test
    fun businessExcludeAndOnly() {
        val business = sms("AMAZON")
        val person = sms("0501234567")
        val book = ContactBook(canRead = true)
        val exclude = MonitorSettings(businessMode = TriMode.EXCLUDE)
        assertEquals(HoldReason.BUSINESS, engine.evaluate(business, exclude, book, noon).reason)
        assertTrue(engine.evaluate(person, exclude, book, noon).forward)
        val only = MonitorSettings(businessMode = TriMode.ONLY)
        assertTrue(engine.evaluate(business, only, book, noon).forward)
        assertEquals(HoldReason.NOT_BUSINESS, engine.evaluate(person, only, book, noon).reason)
    }

    @Test
    fun linksFilter() {
        val linked = sms("050", "see example.com/path")
        val plain = sms("050", "no link here")
        val book = ContactBook(canRead = true)
        assertTrue(engine.evaluate(linked, MonitorSettings(), book, noon).forward)
        val exclude = MonitorSettings(linksMode = TriMode.EXCLUDE)
        assertEquals(HoldReason.HAS_LINK, engine.evaluate(linked, exclude, book, noon).reason)
        assertTrue(engine.evaluate(plain, exclude, book, noon).forward)
        val only = MonitorSettings(linksMode = TriMode.ONLY)
        assertTrue(engine.evaluate(linked, only, book, noon).forward)
        assertEquals(HoldReason.NO_LINK, engine.evaluate(plain, only, book, noon).reason)
    }

    @Test
    fun linkDetectorShapes() {
        val hits = listOf(
            "http://example.com",
            "https://example.com/a?b=1",
            "www.example.com",
            "go to example.com now",
            "example.co.il/path",
            "bit.ly/abc",
            "SEE EXAMPLE.COM today",
        )
        val misses = listOf(
            "hello world",
            "report.pdf",
            "write a@b.com please",
            "version 1.2",
            "price is 12.50 today",
            "e.g. this",
        )
        hits.forEach { assertTrue(it, io.github.kfirs.notificationstogrokbot.filter.Links.containsLink(it)) }
        misses.forEach { assertFalse(it, io.github.kfirs.notificationstogrokbot.filter.Links.containsLink(it)) }
    }

    @Test
    fun keywordsAreCaseInsensitiveAndUserDefined() {
        val settings = MonitorSettings(keywordMode = TriMode.EXCLUDE, keywords = listOf("Invoice", "חשבונית"))
        val book = ContactBook()
        assertEquals(HoldReason.KEYWORD, engine.evaluate(sms("050", "your INVOICE is ready"), settings, book, noon).reason)
        assertEquals(HoldReason.KEYWORD, engine.evaluate(sms("050", "החשבונית בדרך"), settings, book, noon).reason)
        assertTrue(engine.evaluate(sms("050", "just hi"), settings, book, noon).forward)
        val only = settings.copy(keywordMode = TriMode.ONLY)
        assertTrue(engine.evaluate(sms("050", "Invoice 12"), only, book, noon).forward)
        assertEquals(HoldReason.NO_KEYWORD, engine.evaluate(sms("050", "hello"), only, book, noon).reason)
    }

    @Test
    fun allowAndBlockContacts() {
        val dana = SavedContact(lookupKey = "k", name = "Dana", numbers = listOf("0501111111"))
        val book = ContactBook(canRead = true)
        val allow = MonitorSettings(allowlistEnabled = true, allowContacts = listOf(dana))
        assertTrue(engine.evaluate(sms("0501111111", title = "Dana"), allow, book, noon).forward)
        assertEquals(HoldReason.NOT_ON_ALLOWLIST, engine.evaluate(sms("0502222222"), allow, book, noon).reason)
        assertEquals(
            HoldReason.NOT_ON_ALLOWLIST,
            engine.evaluate(sms("050"), MonitorSettings(allowlistEnabled = true), book, noon).reason,
        )
        val both = allow.copy(blocklistEnabled = true, blockContacts = listOf(dana))
        assertEquals(HoldReason.BLOCK_CONTACT, engine.evaluate(sms("0501111111", title = "Dana"), both, book, noon).reason)
    }

    @Test
    fun contactGroupsAllowAndBlock() {
        val keys = Phone.keys("0503334444")
        val book = ContactBook(
            canRead = true,
            numberKeys = keys,
            groupsByKey = keys.associateWith { setOf(7L) },
            names = setOf("omer"),
            groupsByName = mapOf("omer" to setOf(7L)),
        )
        val block = MonitorSettings(groupBlockEnabled = true, blockGroupIds = listOf(7L))
        assertEquals(HoldReason.BLOCK_GROUP, engine.evaluate(sms("0503334444"), block, book, noon).reason)
        val allow = MonitorSettings(groupAllowEnabled = true, allowGroupIds = listOf(9L))
        assertEquals(HoldReason.NOT_IN_ALLOW_GROUP, engine.evaluate(sms("0503334444"), allow, book, noon).reason)
        val open = MonitorSettings(groupAllowEnabled = true, allowGroupIds = listOf(7L))
        assertTrue(engine.evaluate(sms("0503334444"), open, book, noon).forward)
        val unreadable = book.copy(canRead = false)
        assertTrue(engine.evaluate(sms("0503334444"), block, unreadable, noon).forward)
    }

    @Test
    fun whatsappChatTypeFailsOpenWhenUnknown() {
        val direct = wa("Ada", "hi", kind = WaKind.DIRECT)
        val group = wa("Family", "Ada: hi", kind = WaKind.GROUP)
        val unknown = wa("Ada", "hi", kind = WaKind.UNKNOWN)
        val onlyDirect = MonitorSettings(waChatMode = WaChatMode.ONLY_DIRECT)
        assertTrue(engine.evaluate(direct, onlyDirect, ContactBook(), noon).forward)
        assertEquals(HoldReason.WA_NOT_DIRECT, engine.evaluate(group, onlyDirect, ContactBook(), noon).reason)
        assertTrue(engine.evaluate(unknown, onlyDirect, ContactBook(), noon).forward)
        val onlyGroup = MonitorSettings(waChatMode = WaChatMode.ONLY_GROUP)
        assertEquals(HoldReason.WA_NOT_GROUP, engine.evaluate(direct, onlyGroup, ContactBook(), noon).reason)
        assertTrue(engine.evaluate(group, onlyGroup, ContactBook(), noon).forward)
    }

    @Test
    fun whatsappGroupWithoutSenderIsNotMarkedUnknown() {
        val message = wa("Family", "hello", kind = WaKind.GROUP)
        val decision = engine.evaluate(
            message,
            MonitorSettings(unknownMode = TriMode.EXCLUDE),
            ContactBook(canRead = true),
            noon,
        )
        assertTrue(decision.forward)
        assertFalse(Category.UNKNOWN in decision.categories)
        assertTrue(Category.GROUP_CHAT in decision.categories)
    }

    @Test
    fun quietHoursOvernight() {
        val message = sms("050")
        val settings = MonitorSettings(quietMode = QuietMode.ONLY_DURING, quietStartMinute = 22 * 60, quietEndMinute = 7 * 60)
        assertTrue(engine.evaluate(message, settings, ContactBook(), 22 * 60).forward)
        assertTrue(engine.evaluate(message, settings, ContactBook(), 23 * 60 + 30).forward)
        assertTrue(engine.evaluate(message, settings, ContactBook(), 6 * 60 + 59).forward)
        assertEquals(HoldReason.QUIET_OUTSIDE, engine.evaluate(message, settings, ContactBook(), 7 * 60).reason)
        assertEquals(HoldReason.QUIET_OUTSIDE, engine.evaluate(message, settings, ContactBook(), 21 * 60 + 59).reason)
        val pause = settings.copy(quietMode = QuietMode.PAUSE_DURING)
        assertEquals(HoldReason.QUIET_INSIDE, engine.evaluate(message, pause, ContactBook(), 23 * 60).reason)
        assertTrue(engine.evaluate(message, pause, ContactBook(), 12 * 60).forward)
        assertTrue(FilterEngine.inWindow(0, 0, 0))
    }

    @Test
    fun channelToggles() {
        val book = ContactBook()
        assertEquals(HoldReason.CHANNEL_OFF, engine.evaluate(sms("050"), MonitorSettings(smsEnabled = false), book, noon).reason)
        assertTrue(engine.evaluate(wa("Ada", "hi"), MonitorSettings(smsEnabled = false), book, noon).forward)
        assertEquals(
            HoldReason.CHANNEL_OFF,
            engine.evaluate(wa("Ada", "hi"), MonitorSettings(whatsappEnabled = false), book, noon).reason,
        )
    }

    @Test
    fun deduperCollapsesRapidRepeatsOnly() {
        val deduper = Deduper(windowMs = 10_000)
        assertFalse(deduper.isDuplicate("a", 0))
        assertTrue(deduper.isDuplicate("a", 5_000))
        assertFalse(deduper.isDuplicate("a", 11_000))
        assertFalse(deduper.isDuplicate("b", 11_000))
    }

    private fun sms(from: String, text: String = "hello", title: String = from) = Incoming(
        source = Source.SMS,
        fromRaw = from,
        title = title,
        text = text,
        senderNumbers = listOf(from),
        atEpochMs = 1_700_000_000_000,
    )

    private fun wa(
        title: String,
        text: String,
        kind: WaKind = WaKind.DIRECT,
        pkg: String = "com.whatsapp",
        senderNames: List<String> = emptyList(),
    ) = Incoming(
        source = Source.WHATSAPP,
        fromRaw = title,
        title = title,
        text = text,
        packageName = pkg,
        waKind = kind,
        senderNames = senderNames,
        atEpochMs = 1_700_000_000_000,
    )

    private fun bookOf(number: String) = ContactBook(
        canRead = true,
        numberKeys = Phone.keys(number),
        nameByKey = Phone.keys(number).associateWith { "Known" },
    )
}

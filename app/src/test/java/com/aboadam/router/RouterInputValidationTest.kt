package com.aboadam.router

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterInputValidationTest {
    @Test fun acceptsNormalIpv4() = assertTrue(RouterInputValidation.isIpv4Address("192.168.1.1"))
    @Test fun rejectsIpv4OctetAbove255() = assertFalse(RouterInputValidation.isIpv4Address("192.168.1.256"))
    @Test fun rejectsNegativeIpv4Octet() = assertFalse(RouterInputValidation.isIpv4Address("192.168.-1.1"))
    @Test fun rejectsIncompleteIpv4() = assertFalse(RouterInputValidation.isIpv4Address("192.168.1"))
    @Test fun rejectsHostnamesAsIpv4() = assertFalse(RouterInputValidation.isIpv4Address("router.local"))
    @Test fun acceptsTenNetwork() = assertTrue(RouterInputValidation.isPrivateOrLinkLocalIpv4("10.0.0.1"))
    @Test fun accepts172PrivateRange() = assertTrue(RouterInputValidation.isPrivateOrLinkLocalIpv4("172.31.0.1"))
    @Test fun accepts192PrivateRange() = assertTrue(RouterInputValidation.isPrivateOrLinkLocalIpv4("192.168.1.1"))
    @Test fun rejectsPublicIpv4ForRouterAdmin() = assertFalse(RouterInputValidation.isPrivateOrLinkLocalIpv4("8.8.8.8"))
    @Test fun rejectsMulticastIpv4ForRouterAdmin() = assertFalse(RouterInputValidation.isPrivateOrLinkLocalIpv4("224.0.0.1"))
    @Test fun rejectsLoopbackIpv4ForRouterAdmin() = assertFalse(RouterInputValidation.isPrivateOrLinkLocalIpv4("127.0.0.1"))
    @Test fun acceptsColonMac() = assertTrue(RouterInputValidation.isValidUnicastMac("02:11:22:33:44:55"))
    @Test fun acceptsHyphenMac() = assertTrue(RouterInputValidation.isValidUnicastMac("02-11-22-33-44-55"))
    @Test fun rejectsMulticastMac() = assertFalse(RouterInputValidation.isValidUnicastMac("01:11:22:33:44:55"))
    @Test fun rejectsBroadcastMac() = assertFalse(RouterInputValidation.isValidUnicastMac("FF:FF:FF:FF:FF:FF"))
    @Test fun rejectsZeroMac() = assertFalse(RouterInputValidation.isValidUnicastMac("00:00:00:00:00:00"))
    @Test fun acceptsPositiveQuota() = assertTrue(RouterInputValidation.isValidQuotaBytes(1024))
    @Test fun rejectsZeroQuota() = assertFalse(RouterInputValidation.isValidQuotaBytes(0))
    @Test fun acceptsPositiveSpeedLimit() = assertTrue(RouterInputValidation.isValidSpeedLimitKbps(5000, 1000))
    @Test fun rejectsNegativeSpeedLimit() = assertFalse(RouterInputValidation.isValidSpeedLimitKbps(-1, 1000))
    @Test fun rejectsMissingSpeedLimits() = assertFalse(RouterInputValidation.isValidSpeedLimitKbps(null, null))
    @Test fun acceptsValidWeeklySchedule() = assertTrue(RouterInputValidation.isValidAccessSchedule(setOf(1, 2, 7), 480, 1320))
    @Test fun rejectsScheduleWithSameStartAndEnd() = assertFalse(RouterInputValidation.isValidAccessSchedule(setOf(1), 480, 480))
    @Test fun rejectsScheduleMinuteOutsideDay() = assertFalse(RouterInputValidation.isValidAccessSchedule(setOf(1), 1440, 500))
    @Test fun rejectsInvalidWeekday() = assertFalse(RouterInputValidation.isValidAccessSchedule(setOf(8), 100, 200))
    @Test fun rejectsEmptyScheduleDays() = assertFalse(RouterInputValidation.isValidAccessSchedule(emptySet(), 100, 200))
    @Test fun acceptsPrivateHttpGatewayUrl() = assertTrue(RouterInputValidation.isAllowedRouterUrl("http://192.168.1.1/", "192.168.1.1"))
    @Test fun acceptsPrivateHttpsGatewayUrl() = assertTrue(RouterInputValidation.isAllowedRouterUrl("https://192.168.1.1:8443/", "192.168.1.1"))
    @Test fun rejectsDifferentUrlHost() = assertFalse(RouterInputValidation.isAllowedRouterUrl("http://192.168.1.2/", "192.168.1.1"))
    @Test fun rejectsExternalGatewayHost() = assertFalse(RouterInputValidation.isAllowedRouterUrl("http://8.8.8.8/", "8.8.8.8"))
    @Test fun rejectsUrlWithEmbeddedCredentials() = assertFalse(RouterInputValidation.isAllowedRouterUrl("http://user:pass@192.168.1.1/", "192.168.1.1"))
    @Test fun rejectsUrlWithFragment() = assertFalse(RouterInputValidation.isAllowedRouterUrl("http://192.168.1.1/#login", "192.168.1.1"))
}

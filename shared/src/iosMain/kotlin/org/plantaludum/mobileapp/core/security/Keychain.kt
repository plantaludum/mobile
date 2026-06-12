@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package org.plantaludum.mobileapp.core.security

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * Thin wrapper over the iOS Keychain Services API: one generic-password item per
 * [account], grouped under the given [service].
 */
internal class Keychain(private val service: String) {

    fun set(account: String, value: ByteArray): Boolean {
        delete(account)
        val cfService = service.toCFString()
        val cfAccount = account.toCFString()
        val cfData = CFBridgingRetain(value.toNSData())
        val query = newQuery()
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, cfService)
        CFDictionaryAddValue(query, kSecAttrAccount, cfAccount)
        CFDictionaryAddValue(query, kSecValueData, cfData)
        CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)

        val status = SecItemAdd(query, null)

        CFRelease(query)
        CFRelease(cfService)
        CFRelease(cfAccount)
        CFBridgingRelease(cfData)
        return status == errSecSuccess
    }

    fun get(account: String): ByteArray? {
        val cfService = service.toCFString()
        val cfAccount = account.toCFString()
        val query = newQuery()
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, cfService)
        CFDictionaryAddValue(query, kSecAttrAccount, cfAccount)
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)

        val data = memScoped {
            val result = alloc<CFTypeRefVar>()
            if (SecItemCopyMatching(query, result.ptr) == errSecSuccess) {
                (CFBridgingRelease(result.value) as? NSData)?.toByteArray()
            } else {
                null
            }
        }

        CFRelease(query)
        CFRelease(cfService)
        CFRelease(cfAccount)
        return data
    }

    fun delete(account: String) {
        val cfService = service.toCFString()
        val cfAccount = account.toCFString()
        val query = newQuery()
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, cfService)
        CFDictionaryAddValue(query, kSecAttrAccount, cfAccount)

        SecItemDelete(query)

        CFRelease(query)
        CFRelease(cfService)
        CFRelease(cfAccount)
    }

    private fun newQuery() = CFDictionaryCreateMutable(
        kCFAllocatorDefault, 0.convert(),
        kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr,
    )
}

private fun String.toCFString(): CFStringRef? =
    // The Kotlin String bridges to NSString when handed to this ObjC interop call.
    CFBridgingRetain(this)?.reinterpret()

private fun ByteArray.toNSData(): NSData =
    if (isEmpty()) {
        NSData()
    } else {
        usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }
    }

private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size == 0) return ByteArray(0)
    return ByteArray(size).apply {
        usePinned { memcpy(it.addressOf(0), bytes, length) }
    }
}
package org.plantaludum.mobileapp.app.shell

import androidx.navigation.NavType
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.savedstate.write
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import kotlin.enums.enumEntries
import kotlin.reflect.KType
import kotlin.reflect.typeOf

/** An enum argument of a route, carried by its name. An unknown name, from a route saved by another version, gives [fallback]. */
private class EnumNavType<E : Enum<E>>(private val entries: List<E>, private val fallback: E) : NavType<E>(isNullableAllowed = false) {
    override fun put(bundle: SavedState, key: String, value: E) = bundle.write { putString(key, value.name) }
    override fun get(bundle: SavedState, key: String): E = parseValue(bundle.read { getStringOrNull(key) }.orEmpty())
    override fun parseValue(value: String): E = entries.firstOrNull { it.name == value } ?: fallback
    override fun serializeAsValue(value: E): String = value.name
}

private inline fun <reified E : Enum<E>> enumNavType(fallback: E): Pair<KType, NavType<*>> =
    typeOf<E>() to EnumNavType(enumEntries<E>(), fallback)

/**
 * The enum arguments of the routes of the shell. The navigation library reads an enum argument by
 * itself on Android only, and fails at the first composition on iOS, so every destination of the
 * shell receives this map. Add here the enum of a new route argument.
 */
internal val RouteArgumentTypes: Map<KType, NavType<*>> = mapOf(
    enumNavType(TopLevelDestination.Explore),
    enumNavType(NameDisplay.BOTH),
)

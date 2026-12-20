package io.github.alarmanac.app.ui.options

import android.content.Context
import io.github.alarmanac.app.ui.info.openInBrowser

/**
 * Page of Speech Services by Google on Google Play: free offline voices in many
 * languages. Opened by "Download voices" when the phone has no offline voice for the
 * app language.
 */
const val VOICES_STORE_PAGE = "https://play.google.com/store/apps/details?id=com.google.android.tts"

/** Opens [VOICES_STORE_PAGE] in the store app or the browser. */
fun openVoicesStorePage(context: Context) = openInBrowser(context, VOICES_STORE_PAGE)

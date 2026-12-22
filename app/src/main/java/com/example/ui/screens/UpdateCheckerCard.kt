package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val PREFS_NAME = "meal_planner_update_prefs"
private const val KEY_GITHUB_REPO = "github_repo"

private sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(val tag: String, val releaseUrl: String, val notes: String) : UpdateCheckState
    data class Message(val text: String) : UpdateCheckState
}

@Composable
fun AppUpdatesCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    var repoInput by remember {
        mutableStateOf(
            prefs.getString(KEY_GITHUB_REPO, "")
                .orEmpty()
                .ifBlank { "fousee1/Fousee-Mealplanner" }
        )
    }
    var state by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }

    val currentVersion = BuildConfig.VERSION_NAME

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_updates_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text("App version & updates", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Installed: v$currentVersion (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Checks your public GitHub Releases page for a newer version and opens it in your browser so you can download it safely.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it.trim() },
                label = { Text("GitHub repo (owner/repo)") },
                placeholder = { Text("e.g. yourname/meal-planner") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_repo_input")
            )

            Button(
                onClick = {
                    val cleaned = normalizeRepoSlug(repoInput)
                    if (cleaned == null) {
                        state = UpdateCheckState.Message("Enter a valid repo like owner/repo (no extra path).")
                        return@Button
                    }
                    repoInput = cleaned
                    prefs.edit().putString(KEY_GITHUB_REPO, cleaned).apply()
                    state = UpdateCheckState.Checking
                    scope.launch {
                        state = checkLatestGitHubRelease(cleaned, currentVersion)
                    }
                },
                enabled = state !is UpdateCheckState.Checking && repoInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("check_updates_button")
            ) {
                if (state is UpdateCheckState.Checking) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Checking GitHub…")
                } else {
                    Text("Check for updates")
                }
            }

            when (val s = state) {
                UpdateCheckState.Idle, UpdateCheckState.Checking -> Unit
                is UpdateCheckState.UpToDate -> {
                    Text(
                        text = "You're on the latest version (v${s.currentVersion}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                is UpdateCheckState.UpdateAvailable -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "New version available: ${s.tag}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (s.notes.isNotBlank()) {
                                Text(
                                    text = s.notes.take(180),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(s.releaseUrl))
                                    context.startActivity(viewIntent)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_release_page_button")
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open download page")
                            }
                        }
                    }
                }
                is UpdateCheckState.Message -> {
                    Text(
                        text = s.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun normalizeRepoSlug(raw: String): String? {
    val stripped = raw.trim()
        .removePrefix("https://github.com/")
        .removePrefix("http://github.com/")
        .removePrefix("github.com/")
        .trim('/')
        .removeSuffix(".git")
    val parts = stripped.split("/")
    if (parts.size != 2) return null
    val valid = Regex("^[A-Za-z0-9._-]+$")
    return if (valid.matches(parts[0]) && valid.matches(parts[1])) "${parts[0]}/${parts[1]}" else null
}

private suspend fun checkLatestGitHubRelease(repoSlug: String, currentVersion: String): UpdateCheckState =
    withContext(Dispatchers.IO) {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repoSlug/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MealPlannerAndroid")
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                when (resp.code) {
                    404 -> UpdateCheckState.Message(
                        "No public GitHub Release found yet. Make sure the repo is public and has a published Release (tag like v1.1)."
                    )
                    in 200..299 -> {
                        val body = resp.body?.string().orEmpty()
                        val json = JSONObject(body)
                        val tag = json.optString("tag_name").trim()
                        val releaseTitle = json.optString("name").trim()
                        val versionCandidate = if (tag.any { it.isDigit() }) tag else releaseTitle
                        val htmlUrl = json.optString("html_url").trim()
                        val notes = json.optString("body").trim()
                        if (versionCandidate.isBlank() || !htmlUrl.startsWith("https://github.com/")) {
                            return@withContext UpdateCheckState.Message("Release info was incomplete on GitHub.")
                        }
                        if (isNewerVersion(versionCandidate, currentVersion)) {
                            UpdateCheckState.UpdateAvailable(tag = versionCandidate, releaseUrl = htmlUrl, notes = notes)
                        } else {
                            UpdateCheckState.UpToDate(currentVersion)
                        }
                    }
                    else -> UpdateCheckState.Message("GitHub responded with code ${resp.code}. Try again later.")
                }
            }
        } catch (e: Exception) {
            UpdateCheckState.Message("Couldn't reach GitHub: ${e.localizedMessage ?: "check your connection"}.")
        }
    }

private fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
    fun parseParts(v: String): List<Int> =
        v.trim().removePrefix("v").removePrefix("V")
            .split(".")
            .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }

    val r = parseParts(remoteTag)
    val l = parseParts(localVersion)
    val maxLen = maxOf(r.size, l.size)
    for (i in 0 until maxLen) {
        val rv = r.getOrElse(i) { 0 }
        val lv = l.getOrElse(i) { 0 }
        if (rv != lv) return rv > lv
    }
    return false
}

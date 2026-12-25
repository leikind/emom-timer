package be.profy.emom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import be.profy.emom.BuildConfig
import be.profy.emom.R

private const val AUTHOR = "Yuri Leikind"
private const val PUBLISHER = "Profy CommV"
private const val WEBSITE = "http://profy.be"

@Composable
fun AboutScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    BackHandler(onBack = onClose)

    Column(modifier = modifier.fillMaxSize().systemBarsPadding().padding(32.dp)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = stringResource(R.string.version_n, BuildConfig.VERSION_NAME),
                fontSize = 14.sp,
                color = secondary,
            )

            Text(
                text = stringResource(R.string.made_by, AUTHOR, PUBLISHER),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 12.dp),
            )

            Text(
                text = "profy.be",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { uriHandler.openUri(WEBSITE) },
            )

            Text(
                text = stringResource(R.string.copyright),
                fontSize = 14.sp,
                color = secondary,
                modifier = Modifier.padding(top = 12.dp),
            )

            Text(
                text = stringResource(R.string.licensed_under),
                fontSize = 14.sp,
                color = secondary,
            )
        }

        OutlinedButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(stringResource(R.string.close))
        }
    }
}

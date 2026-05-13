package app.smit.android.ui.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    onMatchClicked: (matchId: String) -> Unit,
    onBack: () -> Unit,
    vm: InboxViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("매칭 받은 편지함", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = SmitCream)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SmitMint)
            }
            return@Scaffold
        }
        if (state.matches.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("아직 매칭이 없어요", color = SmitGray, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("Discover에서 먼저 만나자를 보내보세요", color = SmitGray, style = MaterialTheme.typography.bodySmall)
                }
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(SmitCharcoal).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.matches, key = { it.id }) { match ->
                MatchRow(match = match, onClick = { onMatchClicked(match.id) })
            }
        }
    }
}

@Composable
private fun MatchRow(match: InboxViewModel.MatchItem, onClick: () -> Unit) {
    Surface(
        color = SmitCharcoalSoft,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = SmitGray, modifier = Modifier.size(48.dp))
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(
                    match.partnerNickname ?: "익명",
                    color = SmitCream,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (match.partnerAge != null) {
                    Text("${match.partnerAge}세", color = SmitGray, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("약속 제안", color = SmitMint, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

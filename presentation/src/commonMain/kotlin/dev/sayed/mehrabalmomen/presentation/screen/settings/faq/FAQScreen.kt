package dev.sayed.mehrabalmomen.presentation.screen.settings.faq

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import dev.sayed.mehrabalmomen.design_system.component.AppBar
import dev.sayed.mehrabalmomen.design_system.theme.Theme
import dev.sayed.mehrabalmomen.presentation.base.localizedString
import dev.sayed.mehrabalmomen.presentation.screen.settings.faq.components.FAQItem
import zadelmomen.presentation.generated.resources.Res
import zadelmomen.presentation.generated.resources.faq
import zadelmomen.presentation.generated.resources.faq_a1
import zadelmomen.presentation.generated.resources.faq_a10
import zadelmomen.presentation.generated.resources.faq_a11
import zadelmomen.presentation.generated.resources.faq_a12
import zadelmomen.presentation.generated.resources.faq_a2
import zadelmomen.presentation.generated.resources.faq_a3
import zadelmomen.presentation.generated.resources.faq_a4
import zadelmomen.presentation.generated.resources.faq_a5
import zadelmomen.presentation.generated.resources.faq_a6
import zadelmomen.presentation.generated.resources.faq_a7
import zadelmomen.presentation.generated.resources.faq_a8
import zadelmomen.presentation.generated.resources.faq_a9
import zadelmomen.presentation.generated.resources.faq_q1
import zadelmomen.presentation.generated.resources.faq_q10
import zadelmomen.presentation.generated.resources.faq_q11
import zadelmomen.presentation.generated.resources.faq_q12
import zadelmomen.presentation.generated.resources.faq_q2
import zadelmomen.presentation.generated.resources.faq_q3
import zadelmomen.presentation.generated.resources.faq_q4
import zadelmomen.presentation.generated.resources.faq_q5
import zadelmomen.presentation.generated.resources.faq_q6
import zadelmomen.presentation.generated.resources.faq_q7
import zadelmomen.presentation.generated.resources.faq_q8
import zadelmomen.presentation.generated.resources.faq_q9

@Composable
fun FAQScreen(
    navController: NavController
) {
    val faqs = listOf(
        Pair(Res.string.faq_q1, Res.string.faq_a1),
        Pair(Res.string.faq_q5, Res.string.faq_a5),
        Pair(Res.string.faq_q6, Res.string.faq_a6),
        Pair(Res.string.faq_q7, Res.string.faq_a7),
        Pair(Res.string.faq_q8, Res.string.faq_a8),
        Pair(Res.string.faq_q9, Res.string.faq_a9),
        Pair(Res.string.faq_q10, Res.string.faq_a10),
        Pair(Res.string.faq_q11, Res.string.faq_a11),
        Pair(Res.string.faq_q12, Res.string.faq_a12),
        Pair(Res.string.faq_q2, Res.string.faq_a2),
        Pair(Res.string.faq_q3, Res.string.faq_a3),
        Pair(Res.string.faq_q4, Res.string.faq_a4)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.color.surfaces.surface)
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            AppBar(
                onBackClick = { navController.popBackStack() },
                title = localizedString(Res.string.faq)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 16.dp)
            ) {
                items(faqs) { faqItem ->
                    FAQItem(
                        questionRes = faqItem.first,
                        answerRes = faqItem.second
                    )
                }
            }
        }
    }
}

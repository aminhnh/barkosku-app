package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.barkosku.app.R
import com.barkosku.app.model.OnboardingPage
import com.barkosku.app.model.OnboardingPageRepository
import com.barkosku.app.ui.theme.BarkoskuTheme
import kotlinx.coroutines.launch


@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
)  {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                AuthTopAppBar(
                    currentScreenTitle = BarkoskuScreen.Onboarding.title,
                    authTopAppBarType = AuthTopAppBarType.None
                )
            },
        ) { innerPadding ->
            val pages = OnboardingPageRepository.onboardingPages;
            val pagerState = rememberPagerState(pageCount = { pages.size })

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = dimensionResource((R.dimen.padding_medium)))
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.height(640.dp)
                ) { pageIndex ->
                    val page = pages[pageIndex]
                    OnboardingPageContent(page = page)
                }

                val coroutineScope = rememberCoroutineScope()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    repeat(pages.size) { index ->
                        val color = if (pagerState.currentPage == index)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)

                        Box(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .width(16.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (pagerState.currentPage > 0) {
                        FilledIconButton (
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier
                                .size(width = 50.dp, height = 50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowBackIosNew,
                                contentDescription = stringResource(R.string.onboarding_next_button_description),
                                modifier = Modifier
                                    .size(18.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(50.dp))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (pagerState.currentPage == pages.lastIndex) {
                        FilledIconButton (
                            onClick = { onFinish() },
                            modifier = Modifier
                                .size(width = 50.dp, height = 50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowForwardIos,
                                contentDescription = "Mulai",
                                modifier = Modifier
                                    .size(18.dp)
                            )
                        }
                    } else {
                        FilledIconButton (
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier
                                .size(width = 50.dp, height = 50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowForwardIos,
                                contentDescription = stringResource(R.string.onboarding_next_button_description),
                                modifier = Modifier
                                    .size(18.dp)
                            )
                        }
                    }
                }

            }
        }
    }
}

@Composable
fun OnboardingPageContent(page: OnboardingPage) {
    Column() {
        Image(
            painter = painterResource(page.imageRes),
            contentDescription = null,
            modifier = Modifier
                .padding(
                    bottom = 50.dp
                )
                .fillMaxWidth()
                .height(320.dp)
        )
        Text(
            text = stringResource(page.title),
            style = MaterialTheme.typography.displayLarge,
        )
        Text(
            text = stringResource(page.subTitle),
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun OnboardingScreenPreview() {
    BarkoskuTheme {
        OnboardingScreen() {}
    }
}

package br.com.ressonancia.prototype.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.prototype.R

internal data class PrologueSlide(
    val titlePt: String,
    val bodyPt: String,
    val backdropRes: Int
)

internal fun prologueClipIdFor(eraId: String): String =
    if (eraId == EraCatalogue.FUTURO_VOLTERIA) "prologo_volteria" else "prologo_solvarra"

internal fun prologueSlidesFor(eraId: String): List<PrologueSlide> =
    if (eraId == EraCatalogue.FUTURO_VOLTERIA) {
        listOf(
            PrologueSlide(
                titlePt = "Salto pela Fenda",
                bodyPt = "Ao atravessar a Fenda, Rhen e Ilsa emergem séculos à frente em Voltéria — uma metrópole construída sobre as ruínas antigas de Solvarra.",
                backdropRes = R.drawable.arena_volteria_estacao
            ),
            PrologueSlide(
                titlePt = "A Cidade do Dia Perfeito",
                bodyPt = "Aqui, a Rede repete a mesma rotina para apagar lembranças incômodas. A cada turno a energia sobe até a Sobrecarga, amplificando ataques e punindo defesas.",
                backdropRes = R.drawable.arena_volteria_avenida_neon
            ),
            PrologueSlide(
                titlePt = "O Coração da Rede",
                bodyPt = "No centro da cidade, a Aurora Perpétua guarda a Lasca gigante que mantém esse ciclo preso. Rhen e Ilsa reconhecem nela o mesmo anel do Sino do Alvorecer.",
                backdropRes = R.drawable.arena_volteria_coracao_rede
            )
        )
    } else {
        listOf(
            PrologueSlide(
                titlePt = "O Sino Rachado",
                bodyPt = "No alto da serra de Solvarra, o Sino do Alvorecer rachou — soltando cinzas frias e criaturas feitas de ecos que ameaçam cada vila ao redor.",
                backdropRes = R.drawable.bg_tavern_heroes
            ),
            PrologueSlide(
                titlePt = "Duas Faíscas, Um Só Elo",
                bodyPt = "Rhen forja na brasa e provoca os golpes mais pesados; Ilsa tece o gelo, protege a dupla e fortalece cartas. Cada um acende o próprio Supremo ao fundir cartas.",
                backdropRes = R.drawable.bg_ato2_estrada_brasas
            ),
            PrologueSlide(
                titlePt = "Rumo ao Portão de Cinzas",
                bodyPt = "Cada escolha pelos cinco atos molda a jornada e fortalece a Ponte entre vocês até o confronto final contra Kael, General das Cinzas.",
                backdropRes = R.drawable.bg_kael_arena_v2
            )
        )
    }

@Composable
internal fun PrologueScreen(
    eraId: String,
    narration: NarrationHooks,
    onFinish: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val slides = remember(eraId) { prologueSlidesFor(eraId) }
    var slideIndex by rememberSaveable(eraId) { mutableIntStateOf(0) }
    val safeIndex = slideIndex.coerceIn(0, slides.lastIndex)
    val slide = slides[safeIndex]
    val reduced = battleMotionReduced(narration.reducedMotion, systemAnimationsOff())
    val narrator = rememberJourneyNarrator("prologue:$eraId", prologueClipIdFor(eraId), narration)

    BackHandler { onFinish() }

    Box(Modifier.fillMaxSize().background(world.background).testTag("prologue-screen")) {
        Image(
            painter = backdropPainter(slide.backdropRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        world.background.copy(alpha = .72f),
                        world.background.copy(alpha = .45f),
                        world.background.copy(alpha = .94f)
                    )
                )
            )
        )

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (eraId == EraCatalogue.FUTURO_VOLTERIA) "VOLTÉRIA · PRÓLOGO" else "SOLVARRA · PRÓLOGO",
                    color = world.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.weight(1f)
                )
                if (narrator != null) JourneyNarratorControls(narrator, compactVoice = true)
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("prologue-skip")
                ) {
                    Text("Pular", fontWeight = FontWeight.SemiBold)
                }
            }

            if (narrator != null) {
                JourneyNarratorCard(narrator, Modifier.fillMaxWidth(), maxCaptionLines = 2)
            }

            Spacer(Modifier.weight(1f))

            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = { gameSceneTransition(reduced, 180, animateSize = false) },
                label = "prologue-slide"
            ) { idx ->
                val activeSlide = slides[idx]
                GameSurface(
                    color = world.surface.copy(alpha = .94f),
                    shape = GameShapes.Panel,
                    border = BorderStroke(1.dp, world.accent.copy(alpha = .65f)),
                    contentPadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeSlide.titlePt,
                            color = world.accent,
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = GameDisplayFont,
                            modifier = Modifier.semantics { heading() }.testTag("prologue-title")
                        )
                        Text(
                            text = activeSlide.bodyPt,
                            color = world.text,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                slides.indices.forEach { dotIdx ->
                    val active = dotIdx == safeIndex
                    Box(
                        Modifier.padding(horizontal = 4.dp)
                            .size(if (active) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) world.accent else world.muted.copy(alpha = .45f))
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (safeIndex > 0) {
                    GameOutlinedButton(
                        onClick = { slideIndex = safeIndex - 1 },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) {
                        Text("Anterior", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (safeIndex < slides.lastIndex) {
                    GameButton(
                        onClick = { slideIndex = safeIndex + 1 },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("prologue-next")
                    ) {
                        Text("Próximo", fontWeight = FontWeight.Bold)
                    }
                } else {
                    GameButton(
                        onClick = onFinish,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("prologue-finish")
                    ) {
                        Text("Começar jornada", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

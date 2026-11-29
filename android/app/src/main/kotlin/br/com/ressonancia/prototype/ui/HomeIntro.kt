package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.random.Random

private val IntroInk = Color(0xFF100D13)
private val IntroGold = Color(0xFFF5BE6E)
private val IntroIvory = Color(0xFFFFE9C6)
private const val EntranceDurationMs = 2800

// As alturas dos controles são medidas primeiro. A arte ocupa o espaço livre e conserva um
// mínimo em telas curtas, onde o menu pode rolar junto com o restante da abertura.
@Composable
internal fun HomeIntro(diamonds: Int?, animateEntrance: Boolean, menu: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(IntroInk).safeDrawingPadding()) {
        val viewport = maxHeight
        Layout(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("home-scroll"),
            content = {
                HomeIntroStage(diamonds, animateEntrance)
                Box(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
                    menu()
                }
            }
        ) { measurables, constraints ->
            val menuPlaceable = measurables[1].measure(Constraints(maxWidth = constraints.maxWidth))
            val artHeight = maxOf(244.dp.roundToPx(), viewport.roundToPx() - menuPlaceable.height)
            val art = measurables[0].measure(Constraints.fixed(constraints.maxWidth, artHeight))
            layout(art.width, art.height + menuPlaceable.height) {
                art.place(0, 0)
                menuPlaceable.placeRelative((art.width - menuPlaceable.width) / 2, art.height)
            }
        }
    }
}

// Mantém os rostos no espaço entre o título e o menu à medida que o recorte muda.
private val TavernFocus = Alignment { image, frame, _ ->
    IntOffset(
        x = (frame.width - image.width) / 2,
        y = (frame.height * .63f - image.height * .54f).roundToInt().coerceIn(frame.height - image.height, 0)
    )
}

@Composable
private fun HomeIntroStage(diamonds: Int?, animateEntrance: Boolean) {
    val world = LocalWorldVisualTheme.current
    val timeline = remember(animateEntrance) { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(timeline) {
        if (animateEntrance) timeline.animateTo(1f, tween(EntranceDurationMs, easing = LinearEasing))
    }
    val progress = remember(timeline) { { timeline.value } }

    Box(Modifier.fillMaxSize().clipToBounds().testTag("home-intro-stage")) {
        Image(
            painter = painterResource(world.assets.homeBackgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = TavernFocus,
            modifier = Modifier.matchParentSize().graphicsLayer {
                val camera = 1f - reveal(progress(), 0f, .74f)
                scaleX = 1f + .13f * camera
                scaleY = scaleX
            }
        )
        Box(Modifier.matchParentSize().drawWithCache {
            val shade = Brush.verticalGradient(
                0f to IntroInk, .18f to IntroInk.copy(alpha = .86f), .38f to IntroInk.copy(alpha = .26f),
                .58f to Color.Transparent, .77f to IntroInk.copy(alpha = .08f), 1f to IntroInk
            )
            val edges = Brush.horizontalGradient(
                0f to IntroInk.copy(alpha = .50f), .21f to Color.Transparent,
                .79f to Color.Transparent, 1f to IntroInk.copy(alpha = .50f)
            )
            onDrawBehind {
                drawRect(shade)
                drawRect(edges)
            }
        })
        if (animateEntrance) HomeIntroMagic(progress, Modifier.matchParentSize())

        if (diamonds != null) {
            DiamondBalanceChip(diamonds, Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 10.dp), framed = false)
        }
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 22.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HomeIntroEmblem(progress)
            Box(Modifier.widthIn(max = 440.dp).fillMaxWidth().graphicsLayer {
                val shown = reveal(progress(), .15f, .40f)
                alpha = .24f + .76f * shown
                translationY = 9.dp.toPx() * (1f - shown)
            }, contentAlignment = Alignment.Center) {
                HomeIntroWordmark()
            }
            Text(
                "RPG cooperativo de cartas",
                color = IntroIvory, fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = .4.sp,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = Shadow(IntroInk, blurRadius = 9f)),
                modifier = Modifier.graphicsLayer { alpha = .35f + .65f * reveal(progress(), .24f, .48f) }
            )
        }
    }
}

@Composable
private fun HomeIntroWordmark() {
    BoxWithConstraints {
        val density = LocalDensity.current
        val fontSize = (maxWidth.value * .135f).coerceAtMost(56f).sp
        // O logotipo escala pela largura. A descrição e os controles seguem a fonte do Android.
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
            Text(
                "RESSONÂNCIA", fontFamily = GameDisplayFont, fontWeight = FontWeight.Black,
                fontSize = fontSize, lineHeight = fontSize, letterSpacing = .2.sp,
                textAlign = TextAlign.Center, maxLines = 1,
                style = LocalTextStyle.current.copy(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF3D9), IntroGold, Color(0xFFD39858))),
                    shadow = Shadow(IntroInk, Offset(0f, 3f), blurRadius = 12f)
                ),
                modifier = Modifier.semantics { heading() }.testTag("home-intro-title")
            )
        }
    }
}

@Composable
private fun HomeIntroEmblem(progress: () -> Float) {
    Canvas(Modifier.size(width = 108.dp, height = 34.dp)) {
        val joined = reveal(progress(), 0f, .28f)
        val separation = (1f - joined) * 14.dp.toPx()
        val step = 9.dp.toPx()
        val line = 1.dp.toPx()
        val y = center.y
        for (side in -1..1 step 2) {
            val x = center.x + side * (step * .55f + separation)
            val fragment = Path().apply {
                moveTo(x - step, y)
                lineTo(x, y - step * 1.35f)
                lineTo(x + step, y)
                lineTo(x, y + step * 1.35f)
                close()
            }
            drawPath(fragment, if (side < 0f) IntroGold else IntroIvory, style = Stroke(1.45.dp.toPx()))
            val inner = Offset(center.x + side * step * 2.5f, y)
            val outer = Offset(center.x + side * size.width * .5f, y)
            drawLine(Brush.horizontalGradient(listOf(IntroGold.copy(alpha = .55f), Color.Transparent), inner.x, outer.x),
                inner, outer, strokeWidth = line, alpha = joined)
        }
        drawCircle(IntroIvory, radius = 1.6.dp.toPx(), center = center, alpha = joined)
    }
}

private data class IntroSpark(val origin: Offset, val drift: Offset, val start: Float, val radius: Float)

@Composable
private fun HomeIntroMagic(progress: () -> Float, modifier: Modifier) {
    val sparks = remember {
        val random = Random(27)
        List(30) {
            IntroSpark(
                origin = Offset(.15f + random.nextFloat() * .7f, .51f + random.nextFloat() * .38f),
                drift = Offset((random.nextFloat() - .5f) * .31f, -.14f - random.nextFloat() * .32f),
                start = .19f + random.nextFloat() * .34f,
                radius = .7f + random.nextFloat() * 1.3f
            )
        }
    }
    Canvas(modifier) {
        val time = progress()
        if (time >= 1f) return@Canvas
        val origin = Offset(size.width * .47f, size.height * .62f)
        val swell = reveal(time, .12f, .28f) * (1f - reveal(time, .28f, .58f))
        if (swell > 0f) {
            val radius = size.minDimension * .37f
            drawCircle(Brush.radialGradient(listOf(IntroGold.copy(alpha = .46f * swell), Color.Transparent),
                center = origin, radius = radius), radius, origin)
        }
        val wave = reveal(time, .24f, .62f)
        if (wave > 0f && wave < 1f) {
            val waveR = size.minDimension * (.08f + .64f * wave)
            drawCircle(
                Brush.radialGradient(
                    0.00f to Color.Transparent,
                    0.66f to IntroGold.copy(alpha = .08f * (1f - wave)),
                    0.84f to IntroGold.copy(alpha = .38f * (1f - wave)),
                    1.00f to Color.Transparent,
                    center = origin,
                    radius = waveR.coerceAtLeast(1f)
                ),
                radius = waveR,
                center = origin
            )
        }
        for (spark in sparks) {
            val flight = (time - spark.start) / (1f - spark.start)
            if (flight !in 0f..1f) continue
            val position = spark.origin + spark.drift * flight
            val point = Offset(position.x * size.width, position.y * size.height)
            val opacity = reveal(flight, 0f, .16f) * (1f - reveal(flight, .50f, 1f))
            val radius = spark.radius.dp.toPx()
            drawCircle(IntroGold, radius * 2.6f, point, alpha = opacity * .16f)
            drawCircle(IntroIvory, radius, point, alpha = opacity * .82f)
        }
    }
}

private fun reveal(value: Float, start: Float, end: Float): Float {
    val step = ((value - start) / (end - start)).coerceIn(0f, 1f)
    return step * step * (3f - 2f * step)
}

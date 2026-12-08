// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Abertura curta (cerca de 1,6 s): foto de oficina com o nome do app por cima.
 *
 * Foto: "Red car on hydraulic lift", de Max Tcvetkov, no Unsplash
 * (https://unsplash.com/photos/red-car-on-hydraulic-lift-UDzZBqE2BYE), sob a Licença Unsplash
 * (uso gratuito, inclusive comercial). Otimizada para 1080x1919 em WebP (~360 KB) e guardada em
 * drawable-nodpi para o Android não ampliar a imagem conforme a densidade da tela.
 */
@Composable
fun SplashScreen(onAnimationFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    val zoom = remember { Animatable(1.08f) }

    LaunchedEffect(key1 = true) {
        launch { zoom.animateTo(1f, animationSpec = tween(durationMillis = 1600, easing = LinearOutSlowInEasing)) }
        alpha.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 600))
        delay(1000)
        onAnimationFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1114))
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_workshop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.value
                    scaleY = zoom.value
                    this.alpha = alpha.value
                }
        )
        // Escurece o topo (barra de status) e a base (onde fica o nome) para o texto ser legível
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xB30E1114),
                        0.25f to Color(0x330E1114),
                        0.55f to Color(0x660E1114),
                        1f to Color(0xF20E1114)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 56.dp)
                .graphicsLayer { this.alpha = alpha.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mesmo desenho do ícone do app (engrenagem + chave)
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1B1F24))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Logo ProCar",
                    modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.45f; scaleY = 1.45f }
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("ProCar", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Gestão para oficinas mecânicas",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 16.sp
            )
        }
    }
}

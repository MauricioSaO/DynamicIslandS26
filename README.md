# Dynamic Island S26+

App Android em **Kotlin + Jetpack Compose** para replicar a Dynamic Island do iPhone no **Samsung Galaxy S26 Plus**, alinhado automaticamente ao furo da câmera frontal (`DisplayCutout`).

## Recursos implementados
- **Mídia (`MediaSessionManager`):** capa do álbum, espectro animado, barra de progresso, dispositivo de saída Bluetooth e controles Play/Pause/Anterior/Próxima.
- **Chamadas (`CATEGORY_CALL`):** cronômetro ao vivo, botões Atender e Desligar.
- **Timers e Alarmes (`Chronometer`):** contagem regressiva ao vivo e ações Pausar/Cancelar.
- **Live Activities:** captura notificações contínuas com progresso (Uber, iFood, Maps, downloads).
- **Notificações com Resposta Rápida (`RemoteInput`):** leia e responda mensagens direto pela ilha expandida.
- **Eventos do Sistema (`SystemEventsMonitor`):** carregamento/bateria fraca, conexão Bluetooth, modo silencioso/vibrar/som e indicadores de câmera/microfone.
- **Modo Split (2 atividades):** pílula principal + bolinha lateral interativa para alternar entre duas atividades simultâneas.
- **Tela bloqueada:** a ilha some com o celular bloqueado ou com a tela apagada e volta ao desbloquear (opção nas configurações).
- **Timers persistentes:** timers e cronômetro locais sobrevivem a reinício do celular e à morte do processo; o fim é agendado no `AlarmManager` com notificação e som de alarme. Botão **+1 min** no card.
- **Download concluído:** quando uma notificação com barra de progresso termina, a ilha mostra um ✓ de conclusão.
- **Bluetooth detalhado:** identifica fones, headphones, caixas de som, relógios e carros, e mostra a bateria quando o aparelho reporta.
- **Fone com fio:** aviso ao conectar ou desconectar.
- **Agenda com "Entrar":** links de Google Meet, Zoom, Teams e Webex no local ou na descrição do evento viram um botão no card.
- **API local:** outros apps podem mostrar atividades na ilha (veja abaixo).
- **Toque funcionando sob a barra de status:** a barra de status do sistema fica acima de overlays e engole os toques ao lado da câmera; a ilha agora tem uma faixa de toque invisível logo abaixo da barra. Toque expande, toque no card aberto abre o app, toque fora recolhe.
- **Tocar direto na pílula (opcional):** apps comuns ficam abaixo da barra de status, que recebe os toques ao lado da câmera. Ativando *Dynamic Island S26 (toque na ilha)* em Configurações > Acessibilidade, a ilha passa para uma janela de acessibilidade acima da barra e o toque na própria pílula funciona. O serviço não lê a tela nem eventos de outros apps.
- **Motor de molas:** presets Natural, Snappy, Suave e Elástico, seguindo a escala de animação do sistema.
- **Gestos novos:** deslizar para baixo expande (e, com o card aberto, mostra todas as atividades), deslizar para cima recolhe, para o lado alterna/dispensa, compressão ao toque.
- **Blend com One UI (opcional):** barra de status contínua com o card aberto e substituição dos pop-ups, com backup e restauração automáticos. Precisa de `adb shell pm grant com.dynamicisland.s26 android.permission.WRITE_SECURE_SETTINGS`. Desligue antes de desinstalar; se esquecer: `adb shell settings delete secure icon_blacklist` e `adb shell settings put global heads_up_notifications_enabled 1`.
- **Gestos:** toque abre o app, toque longo expande/recolhe, deslizar horizontalmente dispensa.

## Como rodar no Galaxy S26 Plus
1. Abra a pasta `DynamicIslandS26` no **Android Studio**.
2. Aguarde o *Gradle Sync* baixar as dependências (AGP 8.7.3 / Kotlin 2.1.0 / Compose).
3. Conecte o Galaxy S26 Plus via USB (com Depuração USB ativa) e clique em **Run**.
4. No app, conceda as 3 permissões (**Sobrepor a outros apps**, **Acesso às notificações** e **Bluetooth/Notificações**) e toque em **Ativar Dynamic Island**.
5. Use os botões de **Testes rápidos** na tela inicial para validar Timer, Carga e Live Activity na hora.

## API local para outros apps
Desligada por padrão: ative **API local** nas configurações. Copie [`client/IslandClient.kt`](client/IslandClient.kt) para o seu app e declare no manifesto:

```xml
<uses-permission android:name="com.dynamicisland.s26.permission.POST_ISLAND_ACTIVITY" />
<queries><package android:name="com.dynamicisland.s26" /></queries>
```

A permissão é do tipo *dangerous*, então o usuário aprova cada app. Depois:

```kotlin
IslandClient.show(context, id = "build", title = "Compilando…", subtitle = "assembleRelease", progress = 0.4f)
IslandClient.show(context, id = "build", title = "Build concluído", durationMs = 4_000)
IslandClient.dismiss(context, "build")
```

Os ids são separados por app remetente (Android 14+), a duração máxima de um aviso temporário é 60 s e os textos são limitados em tamanho.

## Testes
```bash
gradle testDebugUnitTest
```
O workflow do GitHub compila o APK e roda os testes em todo pull request, sem publicar release.

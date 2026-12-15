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
- **Gestos:** toque abre o app, toque longo expande/recolhe, deslizar horizontalmente dispensa.

## Como rodar no Galaxy S26 Plus
1. Abra a pasta `DynamicIslandS26` no **Android Studio**.
2. Aguarde o *Gradle Sync* baixar as dependências (AGP 8.7.3 / Kotlin 2.1.0 / Compose).
3. Conecte o Galaxy S26 Plus via USB (com Depuração USB ativa) e clique em **Run**.
4. No app, conceda as 3 permissões (**Sobrepor a outros apps**, **Acesso às notificações** e **Bluetooth/Notificações**) e toque em **Ativar Dynamic Island**.
5. Use os botões de **Testes rápidos** na tela inicial para validar Timer, Carga e Live Activity na hora.

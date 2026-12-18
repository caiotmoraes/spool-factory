# U1 Companion

*Antigo Spool Factory. O pacote Android `br.com.caiot.u1spool` continua o mesmo, então instala como atualização por cima do app anterior.*

**Seu celular Android como leitor NFC externo para a Snapmaker U1.**

[Baixar APK](https://github.com/caiotmoraes/spool-factory/releases/latest) · [Página do projeto](https://caiotmoraes.github.io/spool-factory/) · [English](README.md) · [Relatar problema](https://github.com/caiotmoraes/spool-factory/issues)

> **2.0.0:** mesmo visual, abas, fluxos e textos do [U1 Factory Display](https://github.com/caiotmoraes/u1-factory-display) v0.7.0 (U1 Spool Spec v1) — tema claro, Início/Controle/Armazém/NFC/Ajustes, descoberta automática da U1 e Spoolman pelo proxy da U1. Veja [CHANGELOG.md](CHANGELOG.md). Desde a 2.0 a interface usa o tema claro e clean do U1 Factory Display: fundo off-white, cartões brancos, Montserrat e destaque azul suave.

<img src="docs/assets/u1-companion-home.png" alt="Aba Início do U1 Companion no tema claro e clean: progresso da impressão, filamentos T1–T4 e temperaturas. Dados ilustrativos." width="300">

## Ecossistema

O app e o U1 Factory Display formam um par: mesmos fluxos, textos (`spec/strings.json`, pt e en) e formato canônico de `card_uids` (`"A,B"` em hex maiúsculo). Versões compatíveis: **app 2.0.3 ↔ display v0.7.1**.

- Este repositório: aplicativo Android que usa o NFC do celular.
- Tela complementar: [U1 Factory Display](https://github.com/caiotmoraes/u1-factory-display) — painel Waveshare ESP32-S3 (Wi-Fi + PN532), as mesmas 5 abas.

Os dois conversam com a Snapmaker U1 pelo Moonraker (`:7125`), usando o proxy do Spoolman e o SpoolLink.

```mermaid
flowchart LR
  U1["U1<br/>Klipper / Moonraker :7125<br/>+ proxy Spoolman + SpoolLink"]
  D["U1 Factory Display v0.7.1<br/>ESP32-S3 · Wi-Fi · PN532 NFC"]
  A["U1 Companion 2.0.3<br/>Android · NFC do celular"]
  S["spec/ compartilhada<br/>strings.json<br/>card_uids formato A,B"]
  D --> U1
  A --> U1
  D --- S
  A --- S
```

## Para que serve

Leia a tag do rolo pelo celular, aguarde a identificação e insira o filamento em um feeder livre. O aplicativo detecta qual entrada foi ativada, espera terminar a alimentação e associa o rolo àquele feeder. É útil para rolos em drybox e para dispensar a leitura nos leitores internos.

Também inclui escolha manual do rolo/feeder, associação, carregar/retirar filamento, cores e saldo dos rolos, estoque pesquisável, filtro de arquivados e histórico. O visual é claro e clean, o mesmo do U1 Factory Display, com as abas Início, Controle, Armazém, NFC e Ajustes.

## O que você precisa

- Celular Android 8.0+ com NFC. Interface em português brasileiro e inglês.
- Snapmaker U1 com **PAXX12 Extended Firmware e SpoolLink** compatíveis; firmware original da Snapmaker não é suportado.
- Spoolman acessível e tags cadastradas em `extra.card_uids`.
- Celular com acesso à U1 e ao Spoolman por rede local **ou sua própria VPN/Tailscale**.

O desenvolvimento usou a série 2.0.0-paxx12-24. São necessárias as interfaces externas `/printer/filament_detect/set`, `/printer/spoollink/set`, os estados dos feeders e a macro `AUTO_FEEDING`. Outras versões precisam ser validadas. O app não instala firmware, Spoolman ou Tailscale. Não exige ACR122U, leitor USB nem root.

## Modo obrigatório: leitor externo

No Firmware Config da U1, selecione **Filament Detection → External**. Isso interrompe as atualizações dos leitores internos/OpenRFID que podiam apagar a associação feita pelo celular durante o carregamento. A mudança reinicia o Klipper: faça apenas com a impressora ociosa e sem operação nos feeders. O aplicativo verifica esse modo antes de gravar; não muda essa configuração automaticamente.

A versão 1.4 remove regravações/limpezas automáticas em segundo plano e descarta referências antigas das versões anteriores no primeiro uso. Uma entrada fisicamente vazia não aparece como rolo instalado só por ter um ID antigo configurado.

## Instalar e configurar os IPs

1. Baixe o APK na [release mais recente](https://github.com/caiotmoraes/spool-factory/releases/latest) (hoje `Spool-Factory-2.0.3.apk`; o nome do arquivo ainda usa o nome antigo) e abra o arquivo no celular.
2. Autorize a instalação pelo navegador/gerenciador quando o Android solicitar.
3. Ao abrir, a configuração aparece automaticamente: **nenhum IP ou conta vem preenchido**.
4. Informe o endereço da **sua U1** e do **seu Spoolman**. Exemplos: `192.168.1.50` e `http://spoolman.local:7912`. IP sem `http://` também funciona. Use a porta real do seu serviço.
5. Informe chaves de API se forem exigidas. Toque em **Testar**, depois **Salvar** e **Conectar**. A aba Ajustes reabre essas opções.
6. Ative o NFC para ler tags e permita a notificação do monitor. Se usar Tailscale, configure sua conta e seus dispositivos separadamente no aplicativo Tailscale.

## Associação automática

Com o app aberto, aproxime a tag da traseira do celular. Aguarde **Rolo identificado. Insira o filamento no feeder desejado.** Insira em uma única entrada livre e espere **Associado ao feeder N**. O aplicativo verifica o ID do rolo e o UID retornados pela U1.

Tag desconhecida, arquivada ou duplicada, duas entradas ativadas, prazo encerrado ou conexão perdida geram uma orientação de correção, sem anunciar sucesso. Uma nova leitura substitui a espera anterior. A tag não é regravada.

## Troca manual

Toque em **Trocar / associar** no feeder:

1. Se necessário, use **Retirar filamento** no feeder escolhido e aguarde a conclusão.
2. Remova o antigo, insira o novo e aguarde a alimentação inicial terminar.
3. Escolha o rolo ativo no estoque e toque em **Associar rolo ao feeder**.
4. Use **Carregar filamento** para carregar no cabeçote.

Cada ação pede confirmação no celular. Os comandos podem aquecer o bico e movimentar a impressora. Ficam bloqueados durante impressão/pausa, erro, associação pendente ou outra operação. Não há repetição automática de movimentos após uma falha de rede. Desconectar não interrompe um comando que a U1 já recebeu.

## Identificação incompleta

O firmware pode apagar metadados de um canal para `NONE`, ID zero e branco padrão, embora o filamento permaneça inserido. O aplicativo trata isso como informação ausente e busca os dados do rolo pelo ID/UID quando possível. Uma associação confirmada pode ser mantida para a mesma inserção contínua.

Após reinício ou conexão perdida, uma referência antiga aparece como **Última associação · confirme o rolo**. Não é confirmação do rolo físico atual: associe manualmente ou leia novamente. Retirada detectada ou outra tag invalidam a referência. Cores e saldos ausentes não são inventados; o nome da cor é aproximado e o hexadecimal mantém o valor original.

## Beta, privacidade e ajuda

Esta é uma **beta pública inicial**. Há testes de lógica, HTTP simulado e interface. A associação NFC foi utilizada em um Galaxy Z Fold7 na instalação original; a configuração pública e os comandos físicos novos ainda precisam de validação mais ampla. Testes no computador não certificam o hardware.

Mantenha o monitor e a rede ativos durante a troca. NFC exige o app aberto; depois da identificação, a notificação mantém o acompanhamento. Não inicia sozinho após reiniciar o celular. O estoque salvo mostra a data da consulta.

[Privacidade](PRIVACY.md) · [Compilar](BUILDING.md) · [Contribuir](CONTRIBUTING.md) · [Licença MIT](LICENSE) · [Créditos](THIRD_PARTY_NOTICES.md)

Não publique chaves de API, IPs privados, UIDs ou diagnósticos sem revisão nas issues. O repositório e o APK não incluem a rede, conta ou endereço de impressora do autor.


## Cadastro NFC no Armazém

No **Armazém → Novo rolo / NFC**, leia a tag para consultar o Spoolman. O app informa se a tag está livre ou já identifica um rolo, incluindo arquivados, e bloqueia duplicatas. Escolha um filamento do catálogo ou cadastre fabricante, material, nome, cores, densidade e diâmetro. Informe peso líquido inicial/restante e local; confirme para salvar. Na ficha do rolo, é possível adicionar outra tag ou corrigir peso, local e observações.

O Armazém pode funcionar só com o endereço do Spoolman, sem a impressora conectada. A associação a feeders continua específica da U1/paxx12. Ler NFC não descobre automaticamente material/cor de qualquer etiqueta e não grava conteúdo nela. Consultas falhas não são tratadas como tag livre.

O Spoolman legado não oferece uma transação única para criar fabricante, filamento e rolo. Se a rede falhar, confira o estoque antes de repetir. Não há repetição automática de escritas nem transferência silenciosa de tags entre rolos. A verificação de duplicidade é preventiva e não bloqueia alterações simultâneas feitas por outros clientes.


## Ajustes e exclusão

A aba **Ajustes** reúne testes independentes da U1 e do Spoolman. IPs, portas e chaves são configuráveis; chaves opcionais ficam na seção recolhida. O teste apenas consulta os serviços, sem mover a impressora.

Para excluir um rolo, use **Armazém → Ver rolo → Excluir rolo do Spoolman** e digite o número exato na confirmação. É definitivo para esse cadastro e seus vínculos NFC; fabricante e tipo de filamento permanecem no catálogo. A exclusão fica bloqueada se o último estado recebido da U1 indicar o rolo em um feeder ou associação pendente. Retire o filamento e atualize a leitura antes de excluir; o app não conhece associações de outras impressoras.

<img src="docs/assets/u1-companion-warehouse.png" alt="Armazém do U1 Companion com dados ilustrativos" width="300"> <img src="docs/assets/u1-companion-settings.png" alt="Ajustes do U1 Companion com endereços de exemplo" width="300">


## Idioma

A partir da versão 1.8, o app oferece **inglês e português brasileiro**, incluindo confirmações nativas, notificações e mensagens do aplicativo. O modo Automático segue o celular: português quando configurado em português, inglês nos demais idiomas. Para escolher, abra **Ajustes → Idioma → Português / English / Automático → Salvar**. Fechar sem salvar cancela a prévia.

Os dados dos rolos no Spoolman permanecem como você cadastrou. Mudar apenas o idioma mantém a conexão e a associação pendente. Respostas arbitrárias do servidor/firmware e datas históricas gravadas como texto mantêm a forma original.

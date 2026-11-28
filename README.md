# CompareAI

Sistema de Avaliação Comparativa Multicritério de Produtos (AHP-TOPSIS). App Android em Kotlin, Jetpack Compose e MVVM, feito para a disciplina FACOM32503 (Programação para Dispositivos Móveis, UFU, Prof. Cláudio C. Rodrigues).

O usuário escolhe uma categoria (notebooks, smartphones, veículos elétricos ou provedores de nuvem), define a importância relativa dos critérios na escala de Saaty, ajusta os valores dos produtos e recebe o ranking pelo TOPSIS, com o vencedor em destaque. Julgamentos com Razão de Consistência acima de 0,10 bloqueiam o avanço, e o app sugere qual julgamento rever.

| Categorias | AHP com bloqueio | Ranking |
| --- | --- | --- |
| ![](docs/screens/s2-categorias.png) | ![](docs/screens/s5-ahp-inconsistente.png) | ![](docs/screens/s8-ranking.png) |

## Instalar no celular (só testar)

1. No celular Android (8.0 ou mais novo), abra a [página de releases](https://github.com/migpbor/compareai-pdm/releases/latest) e baixe o `CompareAI.apk`.
2. Abra o arquivo baixado. Se o Android pedir, permita "instalar apps desconhecidos" para o navegador ou o gerenciador de arquivos.
3. Se o Play Protect avisar que o app é desconhecido, toque em "Instalar mesmo assim". O APK é assinado com chave de desenvolvimento, por isso o aviso.

Os dados vêm deste repositório (`dataset/`). Sem internet o app abre com a cópia embarcada e mostra a faixa "Offline".

### Roteiro rápido de teste

1. Toque em **Notebooks Corporativos** e veja produtos e detalhes.
2. **Iniciar avaliação**: arraste os controles dos pares de critérios. Deixe um par bem incoerente (por exemplo Desempenho extremamente mais importante que Preço e Preço muito mais importante que Autonomia) e veja o RC passar de 0,10, o alerta vermelho e o botão **Continuar** travado.
3. Toque em **Aplicar sugestão** até o RC voltar para 0,10 ou menos, ou use **Restaurar sugestão**.
4. Ajuste algum valor dos produtos, revise o resumo e toque em **Processar TOPSIS**.
5. Veja o ranking com o vencedor em dourado e abra **Ver análise** (matriz ponderada, A⁺, A⁻ e comparação de métodos).

## Rodar pelo código

### Android Studio (Windows, macOS ou Linux)

1. `git clone https://github.com/migpbor/compareai-pdm.git`
2. Abra a pasta no Android Studio (versão recente, com suporte a AGP 9.5). Ele baixa o Gradle 9.9 pelo wrapper; aceite instalar o SDK 37 se ele pedir.
3. Escolha um emulador ou um celular com depuração USB e clique em **Run**.

### Linha de comando (Linux, sem Android Studio)

O script instala JDK 21 e Android SDK no diretório do usuário, sem sudo (precisa de x86_64 com KVM para o emulador).

```bash
scripts/setup-android.sh     # uma vez por máquina
make check                   # build, lint e 57 testes de JVM
make emulator && make wait-device
make install && make launch
make test-ui                 # 2 testes de fluxo no emulador
make release                 # APK em dist/CompareAI.apk
```

## Arquitetura

Quatro camadas do enunciado em três módulos Gradle:

```mermaid
flowchart LR
  subgraph app [":app"]
    UI["Telas Compose<br/>Material 3"] --> VM["ViewModels<br/>StateFlow"]
  end
  subgraph domain [":domain (Kotlin puro)"]
    AHP["AhpEngine"] --- TOP["TopsisEngine"]
    DEC["DecisionEngine"]
    REPO["CategoryRepository"]
  end
  subgraph data [":data"]
    IMPL["DefaultCategoryRepository"] --> NET["Retrofit<br/>JSON no GitHub"]
    IMPL --> CACHE["cache em arquivo"]
    IMPL --> ASSET["cópia no APK"]
  end
  VM --> DEC
  VM --> REPO
  IMPL -.-> REPO
```

- **UI:** Jetpack Compose e Material 3, tema claro e escuro, vencedor em dourado com estrela.
- **Estado:** cada tela lê um `StateFlow`. As 5 telas da avaliação compartilham um `EvaluationViewModel` com escopo no grafo de navegação aninhado. Cálculos rodam em `Dispatchers.Default`.
- **Motores:** `:domain` é Kotlin puro, sem Android, testado na JVM. Reproduz até 4 casas o exemplo do enunciado (8 critérios, 5 notebooks: RC 0,0149; ranking C, E, A, D, B).
- **Dados:** JSON com 4 categorias por Retrofit. Primeiro abre o cache ou a cópia embarcada; depois atualiza pela rede. Rede caída, erro HTTP, JSON quebrado ou categoria incoerente nunca derrubam a tela.

## Navegação

```mermaid
flowchart LR
  S[Splash] --> C[Categorias] --> P[Produtos] --> D[Detalhe]
  P -->|Iniciar avaliação| A[AHP] -->|RC ≤ 0,10| N[Valores] --> R[Resumo] -->|Processar TOPSIS| K[Ranking] --> X[Análise]
  K -->|Nova avaliação| C
```

## Método

1. **AHP:** matriz pareada na escala de Saaty (só o triângulo superior é pedido; os recíprocos são automáticos). Pesos pela média geométrica; λmax, IC = (λmax − n)/(n − 1) e RC = IC/IR. RC > 0,10 bloqueia.
2. **TOPSIS:** normalização vetorial, ponderação pelos pesos do AHP, soluções ideal (A⁺) e anti-ideal (A⁻) respeitando benefício e custo, distâncias euclidianas d⁺ e d⁻ e coeficiente C* = d⁻/(d⁺ + d⁻).

A tela de análise compara a média geométrica com a normalização de colunas, porque os dois PDFs do enunciado citam métodos diferentes.

## Requisitos do enunciado

| Requisito | Onde |
| --- | --- |
| Matriz pareada dos 5 critérios | tela AHP |
| λmax, IC e RC automáticos | tela AHP, ao vivo |
| Alerta e bloqueio com RC > 0,10 | tela AHP, com sugestão de correção |
| Matriz normalizada e ponderada | tela Análise |
| d⁺, d⁻ e ranking numérico | tela Ranking |
| Splash animada, categorias, produtos, detalhe, resumo | telas S1 a S4 e S7 |
| MVVM + NavHost | `navigation/AppNavHost.kt` |
| Base remota | `data/`, dataset em `dataset/` |

## Testes

| Módulo | Testes | O que garantem |
| --- | --- | --- |
| `:domain` | 24 | números do enunciado, fronteira do RC, tabela IR, reciprocidade, custo e benefício, empates, coluna zero |
| `:data` | 15 | rede ok, 5xx com nova tentativa, 404, timeout, JSON quebrado, versão nova, categoria inválida, cache corrompido, dataset do repo válido |
| `:app` (JVM) | 18 | estados dos ViewModels, bloqueio por RC, sugestão, valores inválidos, processamento |
| `:app` (emulador) | 2 | fluxo completo e bloqueio por RC na tela |

Todo teste foi escrito antes do código e visto falhando.

## Dataset

`dataset/categorias.json` é gerado por `make dataset` (`scripts/gen_dataset.py`), que também desenha as ilustrações em `dataset-images/` e confere que toda matriz sugerida tem RC ≤ 0,10. Produtos e fabricantes são fictícios. O app lê o JSON e as imagens direto deste repositório; a URL fica em `gradle.properties` (`compareai.datasetBaseUrl`).

## Organização do projeto

- `domain/`: modelos e motores AHP e TOPSIS (Kotlin puro).
- `data/`: Retrofit, cache e cópia embarcada do dataset.
- `app/`: telas Compose, ViewModels e navegação.
- `dataset/` e `dataset-images/`: base de categorias e ilustrações.
- `scripts/`: instalação do ambiente, geração e publicação do dataset.
- `docs/screens/`: capturas de todas as telas (tema claro e escuro).
- `dist/CompareAI.apk`: APK pronto para instalar.

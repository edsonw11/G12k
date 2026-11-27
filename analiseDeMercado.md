# PROJETO: PAPAI VAI ME LEVAR À ESCOLA
## Desenvolvimento de um jogo Android 2D em estilo retrô (Pixel Art)

Quero que você desenvolva um jogo completo para Android, com APK instalável, seguindo as especificações abaixo.

O objetivo é criar um jogo extremamente simples, divertido, leve e acessível para crianças de 4 e 5 anos.

Não quero um jogo complexo, com dezenas de fases, menus elaborados, configurações ou mecânicas difíceis.

Quero algo que uma criança pequena consiga aprender a jogar praticamente sozinha.

---

# 1. CONCEITO DO JOGO

**Nome provisório:** Papai Vai Me Levar à Escola.

A história é muito simples:

O papai precisa levar seu filho até a escola.

O jogo começa na casa. O papai pega o filho e começa a caminhada em direção à escola.

Durante o caminho, acontecem pequenas situações:

- O papai encontra frutas e moedas para coletar.
- Precisa desviar de alguns obstáculos.
- Encontra personagens engraçados pelo caminho.
- Precisa atravessar a rua respeitando o semáforo.
- Precisa ficar atento a situações inesperadas, como um ladrão tentando roubar suas moedas.
- Continua caminhando até chegar à escola.

O objetivo principal é chegar à escola com o filho.

A criança deve entender visualmente que está levando o filho para a escola.

A história deve ser transmitida principalmente pelas imagens, sem depender de textos ou instruções longas.

# 2. REFERÊNCIAS DE JOGABILIDADE

Use como inspiração:

**Flappy Bird**
- Controles simples.
- Poucas ações.
- Entendimento imediato.
- Partidas rápidas.
- Desafios fáceis de compreender.

**Worms Zone**
- Coletar itens pelo cenário.
- Sensação de recompensa.
- Pontuação aumentando durante a partida.
- Elementos visuais divertidos e coloridos.

**Jogos clássicos de Atari e Super Nintendo**
- Pixel art.
- Cenários 2D.
- Personagens carismáticos.
- Animações simples.
- Trilha sonora retrô.
- Efeitos sonoros divertidos.

Importante: use essas referências apenas como inspiração. Não copie personagens, sprites, músicas, interfaces ou elementos protegidos dos jogos originais.

# 3. ESTILO VISUAL

Quero uma estética retrô em Pixel Art.

Características:

- Gráficos 2D.
- Visual colorido e alegre.
- Personagens simpáticos.
- Animações simples.
- Cenários com aparência de jogos antigos.
- Cores vivas, sem excesso de elementos na tela.
- Interface limpa.
- Boa leitura em telas pequenas de celulares.

O jogo deve parecer um pequeno jogo clássico de Super Nintendo ou Atari, mas com acabamento visual agradável.

Não quero gráficos 3D.

Não quero efeitos visuais pesados.

Não quero personagens assustadores.

## Personagens principais

**Papai**
- Personagem adulto simpático.
- Aparência divertida.
- Mochila ou roupa casual.
- Deve transmitir a ideia de um pai levando o filho à escola.

**Filho**
- Criança pequena.
- Mochilinha nas costas.
- Deve acompanhar o papai durante todo o percurso.
- Expressões faciais simples e divertidas.

O pai e o filho devem ser visualmente distintos e facilmente reconhecíveis.

O filho precisa estar sempre presente na jornada. Não pode desaparecer durante o percurso.

# 4. MECÂNICA PRINCIPAL

O jogo deve ser lateral, com o cenário se movimentando horizontalmente.

O pai caminha em direção à escola com o filho.

A criança não deve precisar controlar o personagem com joystick ou botões complexos.

## Controles

Priorize controles por toque na tela.

Proposta inicial:

- Toque na tela: pular pequenos obstáculos.
- Segurar o toque: executar um pulo um pouco mais longo, se isso funcionar bem para crianças pequenas.
- Soltar: voltar ao movimento normal.

O personagem deve caminhar automaticamente.

Não quero controles direcionais complexos.

Não quero combinações de botões.

A mecânica deve ser tão simples quanto possível.

Avalie se é melhor utilizar apenas um botão de ação ou se algumas situações podem ser resolvidas automaticamente pelo jogo.

**A criança deve conseguir se concentrar na diversão, não em aprender controles.**

# 5. ELEMENTOS DO CAMINHO

Durante o percurso, o jogador encontrará diferentes situações.

## 5.1. Coletar frutas

Distribua frutas pelo cenário:

- Maçãs.
- Bananas.
- Laranjas.
- Morangos.

Quando o personagem passar por uma fruta ou coletá-la:

- Exibir uma pequena animação.
- Reproduzir um som divertido.
- Incrementar a pontuação.
- Mostrar um efeito visual simples.

As frutas devem ser fáceis de coletar.

Não quero que a criança precise realizar movimentos difíceis para conseguir pegá-las.

## 5.2. Coletar moedas

As moedas são outro elemento de recompensa.

- Aparecem pelo caminho.
- Podem ser coletadas automaticamente quando o personagem passa perto.
- Cada moeda aumenta a pontuação.
- Reproduzem um som agradável.

Não quero loja, compras ou microtransações.

As moedas servem apenas para diversão e pontuação dentro do jogo.

## 5.3. Obstáculos e inimigos

Durante a caminhada podem aparecer:

- Zumbis engraçados.
- Pequenos monstros.
- Cachorros correndo.
- Poças de água.
- Buracos.
- Objetos no caminho.

Os zumbis devem ter aparência caricata, colorida e não assustadora.

Não quero violência, armas, sangue ou cenas de terror.

O objetivo é desviar dos obstáculos, não atacar os personagens.

Quando houver colisão, a consequência deve ser leve:

- Pequena animação.
- Perda de algumas moedas ou pontos.
- Breve pausa.
- Retorno ao percurso.

Evite mortes, telas assustadoras ou punições frustrantes.

## 5.4. Travessia de rua e semáforo

Essa é uma das partes mais importantes do jogo.

Em determinado momento, o papai e o filho chegam a uma faixa de pedestres.

O semáforo estará vermelho para pedestres.

O personagem precisa esperar.

Quando o sinal de pedestres ficar verde:

- Aparece uma indicação visual clara.
- O personagem atravessa.
- A criança recebe uma recompensa ou pontuação.

A criança deve aprender visualmente a importância de esperar o sinal correto para atravessar.

Não permita que o personagem atravesse com o sinal vermelho.

Essa mecânica deve ser educativa, mas sem parecer uma aula.

## 5.5. Situação inesperada: ladrão

Em algum momento da jornada, pode aparecer um personagem tentando roubar as moedas do papai.

A situação deve ser leve e divertida.

Exemplo:

- Aparece um personagem suspeito.
- Ele tenta pegar algumas moedas.
- O jogador precisa desviar ou pular.
- Se conseguir, mantém suas moedas.

Não quero armas, violência ou situações assustadoras.

O ladrão deve ser apresentado como um obstáculo cômico, sem ensinar ou detalhar comportamentos criminosos.

# 6. ESTRUTURA DA JORNADA

A primeira versão deve ter uma única fase completa.

A jornada pode ser dividida em pequenos trechos:

1. Casa: o papai pega o filho.
2. Bairro: começa a caminhada e aparecem frutas e moedas.
3. Parque: aparecem obstáculos divertidos.
4. Rua: é necessário esperar o semáforo abrir.
5. Bairro final: aparecem os últimos desafios.
6. Escola: o papai chega com o filho.

A progressão deve ser curta.

Sugestão: uma partida completa deve durar aproximadamente 2 a 4 minutos.

Não transforme a fase em um percurso interminável.

A criança precisa conseguir chegar ao objetivo e experimentar a sensação de conclusão.

# 7. SISTEMA DE DIFICULDADE

A dificuldade deve ser extremamente baixa.

O jogo é destinado a crianças de 4 e 5 anos.

Regras:

- Personagem com velocidade controlada.
- Obstáculos espaçados.
- Frutas e moedas fáceis de coletar.
- Tempo generoso para reagir.
- Sem sequências complicadas de pulos.
- Sem necessidade de reflexos muito rápidos.
- Sem perda de progresso por erros pequenos.

Se a criança errar, deve conseguir continuar.

Não quero um jogo frustrante.

A prioridade é diversão, exploração e sensação de conquista.

# 8. FINAL DA FASE

Quando o papai chegar à escola:

- A escola aparece em destaque.
- O filho fica feliz.
- O papai entrega o filho na escola.
- Aparece uma animação de comemoração.
- Exibir quantas frutas e moedas foram coletadas.
- Mostrar uma mensagem positiva, como "Muito bem! Você chegou à escola!".

Disponibilizar um botão grande para jogar novamente.

Não exigir cadastro, login ou conexão com a internet.

# 9. TELAS DO JOGO

Mantenha apenas o necessário.

## Tela inicial
- Nome do jogo.
- Papai e filho em destaque.
- Botão grande "JOGAR".
- Música alegre e curta.

## Tela de jogo
- Cenário ocupando praticamente toda a tela.
- Papai e filho.
- Frutas e moedas.
- Pontuação visível.
- Poucos elementos na interface.

## Tela de conclusão
- Papai e filho chegando à escola.
- Animação de comemoração.
- Pontuação.
- Botão "JOGAR NOVAMENTE".

Não criar menus de configurações complexos.

# 10. ÁUDIO

Utilize sons simples e agradáveis:

- Música retrô alegre.
- Som de coleta de moeda.
- Som de coleta de frutas.
- Som de pulo.
- Som de comemoração.
- Som suave para sinalizar o semáforo.

O áudio deve ser leve e não irritante.

Permitir silenciar a música e os efeitos sonoros.

Utilize sons originais ou de licença adequada. Não copie músicas de jogos existentes.

# 11. REQUISITOS TÉCNICOS

Quero um aplicativo Android leve.

Antes de escolher a tecnologia:

1. Avalie a melhor opção para um jogo 2D simples.
2. Priorize baixo consumo de memória e processamento.
3. Evite frameworks desnecessariamente pesados.
4. Não utilize servidores ou backend.
5. Não dependa de internet.
6. Não solicite permissões desnecessárias.
7. Não inclua anúncios.
8. Não inclua compras dentro do aplicativo.

Considere uma implementação com Godot 2D, se for adequada ao ambiente disponível, ou outra tecnologia leve que permita gerar um APK Android de maneira confiável.

Não utilize uma WebView apenas para simular um jogo nativo se houver uma alternativa mais apropriada.

O jogo deve funcionar em celulares Android comuns, inclusive aparelhos de entrada.

## Requisitos de desempenho

- Meta de 60 FPS em aparelhos compatíveis.
- Boa responsividade ao toque.
- Carregamento rápido.
- APK de tamanho reduzido.
- Sem travamentos durante a partida.
- Compatibilidade com diferentes proporções de tela.
- Suporte a orientação horizontal (landscape).

# 12. DIRETRIZES DE DESENVOLVIMENTO

Antes de implementar:

1. Analise o ambiente de desenvolvimento.
2. Escolha a tecnologia.
3. Apresente uma arquitetura simples.
4. Defina como serão criados os sprites e animações.
5. Planeje a geração do APK.

Não complique a arquitetura.

Não crie abstrações desnecessárias.

Não transforme um jogo pequeno em um projeto de engenharia excessivo.

Priorize código simples, organizado e fácil de manter.

Os gráficos podem ser criados como sprites originais em Pixel Art. Não utilize imagens aleatórias de internet sem verificar licença e adequação.

Se utilizar geração de imagens, garanta consistência visual entre os personagens, cenários e animações.

# 13. TESTES OBRIGATÓRIOS

Antes de entregar:

- Verifique se o jogo inicia corretamente.
- Teste os controles por toque.
- Teste coleta de frutas e moedas.
- Teste colisões.
- Teste a travessia com semáforo.
- Teste a situação do ladrão.
- Teste a conclusão da fase.
- Teste o botão de reiniciar.
- Teste diferentes resoluções.
- Verifique se não existem elementos cortados na tela.
- Verifique o desempenho em Android.

Se possível, execute também em um emulador Android.

Não declare que testou em dispositivo real se não realizou esse teste.

# 14. ENTREGÁVEIS

Quero receber:

1. Projeto completo e código-fonte.
2. APK Android instalável.
3. Instruções para instalar o APK.
4. Instruções para gerar uma nova versão.
5. Resumo das tecnologias utilizadas.
6. Relatório dos testes realizados.

O APK deve ser gerado em uma pasta de distribuição claramente identificada.

Não basta entregar uma demonstração visual ou protótipo.

Quero o jogo funcionando, jogável do início ao fim.

# 15. LIBERDADE CRIATIVA

Você pode melhorar a ideia original, desde que preserve a essência:

- Papai levando o filho à escola.
- Caminhada divertida.
- Coleta de frutas e moedas.
- Pequenos obstáculos.
- Travessia segura.
- Chegada à escola.

Se identificar uma mecânica que deixe o jogo mais divertido e simples para uma criança de 4 ou 5 anos, pode sugerir.

Entretanto, não adicione complexidade sem necessidade.

**A regra principal é: simplicidade acima de tudo.**

# 16. CRITÉRIO FINAL DE SUCESSO

Imagine uma criança de 4 anos pegando o celular.

Ela abre o jogo, vê o papai e o filho, aperta JOGAR e começa a brincar.

Sem precisar ler instruções, sem precisar de ajuda de um adulto para entender os controles e sem ficar frustrada com a dificuldade.

Ela coleta frutas, pega moedas, desvia de obstáculos, espera o semáforo e finalmente chega à escola com o papai.

Ao terminar, quer jogar novamente.

**Esse é o jogo que quero construir.**   Uma sugestão minha para a primeira versão Eu faria o jogo em formato horizontal, com o cenário andando da direita para a esquerda.  E começaria com apenas três ações:
- Caminhar automaticamente.
- Pular ao tocar na tela.
- Esperar automaticamente o semáforo abrir, com uma pequena interação para a criança participar.
Uma decisão de design que considero muito importante: não colocaria vidas, game over ou dificuldade crescente na primeira versão. A criança deve conseguir terminar a jornada. A diversão está em levar o filho à escola, descobrir coisas pelo caminho e coletar recompensas.

Assim teremos um jogo pequeno, leve e com uma identidade própria, sem tentar competir com jogos enormes.
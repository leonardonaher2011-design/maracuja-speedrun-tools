# Maracuja Speedrun Tools (Fabric 1.16.1)

## Gerar o JAR pelo GitHub
1. Crie um repositório e envie o conteúdo desta pasta (incluindo .github/workflows/build.yml).
2. Aba Actions > "Compilar mod" > abra a execução.
3. Baixe o artefato "maracuja-jar" e extraia. Use o JAR sem "-sources" no nome.

## Gerar no PC
JDK 17 e Gradle 8.8: `gradle build`. O JAR sai em build/libs (bytecode Java 8).

## Instalar
Fabric Loader para 1.16.1; coloque na pasta mods o JAR e o Fabric API 0.18.0+build.387-1.16.1.

## Atalhos
K cronômetro | J split | U zerar | H HUD | O menu

## Treino
Só funciona em mundo de um jogador com nome começando em "Treino". Ele limpa o inventário
e constrói uma arena em volta de 0 100 0.

## Limites
- Cronômetro em tempo real (RTA); o IGT é papel do SpeedRunIGT, que roda em paralelo sem integração.
- Splits automáticos só em um jogador e em mundo novo.
- LiveSplit: ative no menu e inicie o LiveSplit Server (porta 16834).
- Não use em runs oficiais: o mod não está em listas de mods permitidos.

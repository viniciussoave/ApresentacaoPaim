# RMSHE – Recursive Mean-Separate Histogram Equalization
 
Plugin para o [ImageJ](https://imagej.net/) que melhora o contraste de imagens em escala de cinza (8-bit) sem alterar demais o brilho médio.
 
## Por que isso existe
 
A equalização de histograma convencional melhora o contraste, mas tende a deslocar o brilho médio da imagem, o que deixa o resultado artificial e pode estourar regiões claras ou escuras. A RMSHE resolve isso dividindo o histograma recursivamente pela média de intensidade em `2^r` partes e equalizando cada uma separadamente, de modo que o brilho original é preservado. O parâmetro `r` controla o equilíbrio: quanto maior, mais o brilho é preservado e menor o ganho de contraste (`r = 0` equivale à equalização convencional).
 
Este código foi desenvolvido com base no artigo de **Soong-Der Chen e Abd Rahman Ramli**, *Contrast enhancement using recursive mean-separate histogram equalization for scalable brightness preservation* (IEEE Transactions on Consumer Electronics, 2003).
 
## Uso
 
1. Coloque `RMSHE_Plugin.java` e `ImageAccess.java` na pasta `plugins/` do ImageJ e compile com `Plugins > Compile and Run...`.
2. Abra uma imagem 8-bit e execute o plugin pelo menu `Plugins`.
3. Escolha o nível de recursão `r` (padrão: 2). O resultado abre em uma nova janela.
 

import ij.IJ;
import ij.ImagePlus;
import ij.gui.GenericDialog;
import ij.plugin.filter.PlugInFilter;
import ij.process.ImageProcessor;

import java.util.ArrayList;
import java.util.List;

public class RMSHE_Plugin implements PlugInFilter {

    private int r = 2; // Nível de recursão padrão (2^2 = 4 sub-histogramas)
    private ImagePlus imp;

    @Override
    public int setup(String arg, ImagePlus imp) {
        this.imp = imp;

        if (imp == null) {
            IJ.error("RMSHE Erro", "Nenhuma imagem esta aberta!\nPor favor, abra uma imagem antes de executar.");
            return DONE;
        }

        if (imp.getType() != ImagePlus.GRAY8) {
            IJ.error("RMSHE Tipo Incompativel",
                "O plugin RMSHE requer uma imagem em escala de cinza (8-bit Grayscale).\n\n" +
                "Va no menu 'Image > Type > 8-bit' e tente novamente.");
            return DONE;
        }

        GenericDialog dialog = new GenericDialog("RMSHE");
        dialog.addNumericField("Nivel de Recursao (r):", r, 0, 5,
                "0 = HE convencional | 1 = BBHE (2 partes) | 2 = RMSHE (4 partes) | 3 = 8 partes");
        dialog.showDialog();

        if (dialog.wasCanceled()) {
            return DONE;
        }

        r = (int) dialog.getNextNumber();
        if (r < 0) r = 0;

        return DOES_8G | NO_CHANGES;
    }

    @Override
    public void run(ImageProcessor ip) {
        ImageAccess input = new ImageAccess(ip);
        int nx = input.getWidth();
        int ny = input.getHeight();

        // Calcular o histograma da imagem
        int[] hist = new int[256];
        for (int x = 0; x < nx; x++) {
            for (int y = 0; y < ny; y++) {
                int val = (int) Math.round(input.getPixel(x, y));
                val = Math.min(255, Math.max(0, val));
                hist[val]++;
            }
        }

        // Calcular os limites dos 2^r sub-histogramas divididos pelas médias
        List<Integer> bounds = computeBounds(hist, 0, 255, r);

        // Construir a Lookup table (LUT)
        int[] lut = new int[256];
        for (int i = 0; i < bounds.size() - 1; i++) {
            int xMin = bounds.get(i);
            int xMax = bounds.get(i + 1);

            if (xMin > xMax) continue;

            long subTotalPixels = 0;
            for (int k = xMin; k <= xMax; k++) {
                subTotalPixels += hist[k];
            }

            if (subTotalPixels == 0) {
                for (int k = xMin; k <= xMax; k++) {
                    lut[k] = k;
                }
                continue;
            }

            long cumulativeSum = 0;
            for (int k = xMin; k <= xMax; k++) {
                cumulativeSum += hist[k];
                double cdf = (double) cumulativeSum / subTotalPixels;
                int newValue = (int) Math.round(xMin + (xMax - xMin) * cdf);
                lut[k] = Math.min(255, Math.max(0, newValue));
            }
        }

        ImageAccess output = new ImageAccess(nx, ny);

        // Preencher a nova imagem aplicando a LUT com putPixel(x, y, val)
        for (int x = 0; x < nx; x++) {
            for (int y = 0; y < ny; y++) {
                int originalVal = (int) Math.round(input.getPixel(x, y));
                originalVal = Math.min(255, Math.max(0, originalVal));
                output.putPixel(x, y, lut[originalVal]);
            }
        }

        String newTitle = imp.getShortTitle() + " (RMSHE r=" + r + ")";
        output.show(newTitle);
    }

    // Calcula recursivamente as fronteiras de cada sub-histograma dividindo pela média.
    
    private List<Integer> computeBounds(int[] hist, int min, int max, int currentR) {
        List<Integer> bounds = new ArrayList<>();

        if (currentR == 0 || min >= max) {
            bounds.add(min);
            bounds.add(max);
            return bounds;
        }

        long sumIntensity = 0;
        long sumCount = 0;
        for (int k = min; k <= max; k++) {
            sumIntensity += (long) k * hist[k];
            sumCount += hist[k];
        }

        int mean;
        if (sumCount == 0) {
            mean = (min + max) / 2;
        } else {
            mean = (int) Math.round((double) sumIntensity / sumCount);
        }

        mean = Math.min(max, Math.max(min, mean));

        int leftMax = mean;
        int rightMin = (mean < max) ? mean + 1 : max;

        List<Integer> leftBounds = computeBounds(hist, min, leftMax, currentR - 1);
        List<Integer> rightBounds = computeBounds(hist, rightMin, max, currentR - 1);

        bounds.addAll(leftBounds);
        for (int b : rightBounds) {
            if (bounds.isEmpty() || bounds.get(bounds.size() - 1) != b) {
                bounds.add(b);
            }
        }

        return bounds;
    }
}

package loganalyser.stats;

import java.util.Arrays;

public class TDigest {
    private final double compression;
    private double[] mean;
    private double[] weight;
    private int size;
    private long totalWeight;

    private final double[] buffer;
    private int bufferSize;
    private static final int BUFFER_CAPACITY = 500;

    public TDigest(double compression) {
        this.compression = compression;
        int capacity = (int) (6 * compression) + 10;
        this.mean = new double[capacity];
        this.weight = new double[capacity];
        this.size = 0;
        this.totalWeight = 0;
        this.buffer = new double[BUFFER_CAPACITY];
        this.bufferSize = 0;
    }

    public TDigest() {
        this(100);
    }

    public void add(double value) {
        buffer[bufferSize++] = value;
        if (bufferSize >= BUFFER_CAPACITY) {
            flushBuffer();
        }
    }

    private void flushBuffer() {
        if (bufferSize == 0) return;

        int totalCentroids = size + bufferSize;
        double[] allMeans = new double[totalCentroids];
        double[] allWeights = new double[totalCentroids];

        System.arraycopy(mean, 0, allMeans, 0, size);
        System.arraycopy(weight, 0, allWeights, 0, size);
        for (int i = 0; i < bufferSize; i++) {
            allMeans[size + i] = buffer[i];
            allWeights[size + i] = 1;
        }

        totalWeight += bufferSize;
        bufferSize = 0;

        sortCentroids(allMeans, allWeights, totalCentroids);

        if (totalCentroids > mean.length) {
            int newCap = totalCentroids * 2;
            mean = new double[newCap];
            weight = new double[newCap];
        }

        mean[0] = allMeans[0];
        weight[0] = allWeights[0];
        size = 1;
        double cumWeight = allWeights[0];

        for (int i = 1; i < totalCentroids; i++) {
            double qRight = (cumWeight + allWeights[i] / 2.0) / totalWeight;
            double maxW = Math.max(1, 4 * compression * Math.sqrt(qRight * (1 - qRight)));
            double proposedWeight = weight[size - 1] + allWeights[i];

            if (proposedWeight <= maxW) {
                double totalW = weight[size - 1] + allWeights[i];
                mean[size - 1] = (mean[size - 1] * weight[size - 1] + allMeans[i] * allWeights[i]) / totalW;
                weight[size - 1] = totalW;
            } else {
                if (size >= mean.length) {
                    mean = Arrays.copyOf(mean, mean.length * 2);
                    weight = Arrays.copyOf(weight, weight.length * 2);
                }
                mean[size] = allMeans[i];
                weight[size] = allWeights[i];
                size++;
            }
            cumWeight += allWeights[i];
        }
    }

    private void sortCentroids(double[] means, double[] weights, int n) {
        for (int i = 1; i < n; i++) {
            double tmpM = means[i];
            double tmpW = weights[i];
            int j = i - 1;
            while (j >= 0 && means[j] > tmpM) {
                means[j + 1] = means[j];
                weights[j + 1] = weights[j];
                j--;
            }
            means[j + 1] = tmpM;
            weights[j + 1] = tmpW;
        }
    }

    public double quantile(double q) {
        flushBuffer();

        if (size == 0) {
            return 0;
        }

        if (size == 1) {
            return mean[0];
        }

        if (q <= 0) return mean[0];
        if (q >= 1) return mean[size - 1];

        double targetWeight = q * totalWeight;

        double cumWeight = weight[0] / 2.0;
        if (targetWeight <= cumWeight) {
            return mean[0];
        }

        for (int i = 0; i < size - 1; i++) {
            double dw = (weight[i] + weight[i + 1]) / 2.0;
            if (targetWeight <= cumWeight + dw) {
                double fraction = (targetWeight - cumWeight) / dw;
                return mean[i] + fraction * (mean[i + 1] - mean[i]);
            }
            cumWeight += dw;
        }

        return mean[size - 1];
    }

    public long count() {
        return totalWeight + bufferSize;
    }
}

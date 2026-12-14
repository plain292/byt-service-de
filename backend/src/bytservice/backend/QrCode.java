package bytservice.backend;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Генератор QR-кода: байтовый режим, уровень коррекции L, версии 1–10 (до 214 байт текста).
 * Реализует стандарт ISO/IEC 18004: служебные элементы, код Рида — Соломона, маски и штрафы.
 */
public class QrCode {
    private static final int MIN_VERSION = 1;
    private static final int MAX_VERSION = 10;
    private static final int[] TOTAL_CODEWORDS = {0, 26, 44, 70, 100, 134, 172, 196, 242, 292, 346};
    private static final int[] ECC_PER_BLOCK = {0, 7, 10, 15, 20, 26, 18, 20, 24, 30, 18};
    private static final int[] BLOCK_COUNT = {0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 4};
    private static final int[][] ALIGNMENT = {{}, {}, {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34},
            {6, 22, 38}, {6, 24, 42}, {6, 26, 46}, {6, 28, 50}};

    private final int version;
    private final int size;
    private final boolean[][] modules;
    private final boolean[][] isFunction;

    public QrCode(String text) {
        byte[] payload = text.getBytes(StandardCharsets.UTF_8);
        version = chooseVersion(payload.length);
        size = 17 + 4 * version;
        modules = new boolean[size][size];
        isFunction = new boolean[size][size];
        drawFunctionPatterns();
        byte[] codewords = addEccAndInterleave(buildDataCodewords(payload));
        drawCodewords(codewords);
        applyBestMask();
    }

    public int getSize() {
        return size;
    }

    public boolean getModule(int x, int y) {
        return modules[y][x];
    }

    public BufferedImage toImage(int scale, int border) {
        int imageSize = (size + border * 2) * scale;
        BufferedImage image = new BufferedImage(imageSize, imageSize, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < imageSize; y++) {
            for (int x = 0; x < imageSize; x++) {
                int moduleX = x / scale - border;
                int moduleY = y / scale - border;
                boolean dark = moduleX >= 0 && moduleY >= 0 && moduleX < size && moduleY < size
                        && modules[moduleY][moduleX];
                image.setRGB(x, y, dark ? Color.BLACK.getRGB() : Color.WHITE.getRGB());
            }
        }
        return image;
    }

    private static int dataCapacity(int version) {
        return TOTAL_CODEWORDS[version] - ECC_PER_BLOCK[version] * BLOCK_COUNT[version];
    }

    private static int chooseVersion(int payloadLength) {
        for (int version = MIN_VERSION; version <= MAX_VERSION; version++) {
            int lengthBits = version < 10 ? 8 : 16;
            int neededBits = 4 + lengthBits + payloadLength * 8;
            if (neededBits <= dataCapacity(version) * 8) {
                return version;
            }
        }
        throw new IllegalArgumentException("Текст слишком длинный для QR-кода (максимум 214 байт)");
    }

    private byte[] buildDataCodewords(byte[] payload) {
        List<Boolean> bits = new ArrayList<>();
        appendBits(bits, 0b0100, 4);
        appendBits(bits, payload.length, version < 10 ? 8 : 16);
        for (byte value : payload) {
            appendBits(bits, value & 0xFF, 8);
        }
        int capacityBits = dataCapacity(version) * 8;
        appendBits(bits, 0, Math.min(4, capacityBits - bits.size()));
        while (bits.size() % 8 != 0) {
            bits.add(false);
        }
        byte[] result = new byte[dataCapacity(version)];
        for (int i = 0; i < bits.size(); i++) {
            if (bits.get(i)) {
                result[i / 8] |= 1 << (7 - i % 8);
            }
        }
        int filledBytes = bits.size() / 8;
        for (int i = filledBytes; i < result.length; i++) {
            result[i] = (byte) ((i - filledBytes) % 2 == 0 ? 0xEC : 0x11);
        }
        return result;
    }

    private static void appendBits(List<Boolean> bits, int value, int count) {
        for (int i = count - 1; i >= 0; i--) {
            bits.add(((value >>> i) & 1) != 0);
        }
    }

    private byte[] addEccAndInterleave(byte[] data) {
        int blocks = BLOCK_COUNT[version];
        int eccLength = ECC_PER_BLOCK[version];
        int shortBlocks = blocks - TOTAL_CODEWORDS[version] % blocks;
        int shortBlockLength = TOTAL_CODEWORDS[version] / blocks;
        byte[] divisor = reedSolomonDivisor(eccLength);
        byte[][] blockData = new byte[blocks][];
        byte[][] blockEcc = new byte[blocks][];
        int offset = 0;
        for (int i = 0; i < blocks; i++) {
            int length = shortBlockLength - eccLength + (i < shortBlocks ? 0 : 1);
            blockData[i] = java.util.Arrays.copyOfRange(data, offset, offset + length);
            blockEcc[i] = reedSolomonRemainder(blockData[i], divisor);
            offset += length;
        }
        byte[] result = new byte[TOTAL_CODEWORDS[version]];
        int position = 0;
        for (int i = 0; i <= shortBlockLength - eccLength; i++) {
            for (int j = 0; j < blocks; j++) {
                if (i < blockData[j].length) {
                    result[position++] = blockData[j][i];
                }
            }
        }
        for (int i = 0; i < eccLength; i++) {
            for (int j = 0; j < blocks; j++) {
                result[position++] = blockEcc[j][i];
            }
        }
        return result;
    }

    private static byte[] reedSolomonDivisor(int degree) {
        byte[] result = new byte[degree];
        result[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                result[j] = (byte) multiply(result[j] & 0xFF, root);
                if (j + 1 < degree) {
                    result[j] ^= result[j + 1];
                }
            }
            root = multiply(root, 0x02);
        }
        return result;
    }

    private static byte[] reedSolomonRemainder(byte[] data, byte[] divisor) {
        byte[] result = new byte[divisor.length];
        for (byte value : data) {
            int factor = (value ^ result[0]) & 0xFF;
            System.arraycopy(result, 1, result, 0, result.length - 1);
            result[result.length - 1] = 0;
            for (int i = 0; i < result.length; i++) {
                result[i] ^= (byte) multiply(divisor[i] & 0xFF, factor);
            }
        }
        return result;
    }

    // Умножение в поле GF(2^8) с полиномом 0x11D
    private static int multiply(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z;
    }

    private void setFunction(int x, int y, boolean dark) {
        modules[y][x] = dark;
        isFunction[y][x] = true;
    }

    private void drawFunctionPatterns() {
        for (int i = 0; i < size; i++) {
            setFunction(6, i, i % 2 == 0);
            setFunction(i, 6, i % 2 == 0);
        }
        drawFinder(3, 3);
        drawFinder(size - 4, 3);
        drawFinder(3, size - 4);
        int[] positions = ALIGNMENT[version];
        for (int i = 0; i < positions.length; i++) {
            for (int j = 0; j < positions.length; j++) {
                boolean overlapsFinder = (i == 0 && j == 0) || (i == 0 && j == positions.length - 1)
                        || (i == positions.length - 1 && j == 0);
                if (!overlapsFinder) {
                    drawAlignment(positions[i], positions[j]);
                }
            }
        }
        drawFormatBits(0);
        drawVersion();
    }

    private void drawFinder(int centerX, int centerY) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int distance = Math.max(Math.abs(dx), Math.abs(dy));
                int x = centerX + dx;
                int y = centerY + dy;
                if (x >= 0 && x < size && y >= 0 && y < size) {
                    setFunction(x, y, distance != 2 && distance != 4);
                }
            }
        }
    }

    private void drawAlignment(int centerX, int centerY) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                setFunction(centerX + dx, centerY + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
            }
        }
    }

    private void drawFormatBits(int mask) {
        int data = (0b01 << 3) | mask;
        int remainder = data;
        for (int i = 0; i < 10; i++) {
            remainder = (remainder << 1) ^ ((remainder >>> 9) * 0x537);
        }
        int bits = ((data << 10) | remainder) ^ 0x5412;
        for (int i = 0; i <= 5; i++) {
            setFunction(8, i, getBit(bits, i));
        }
        setFunction(8, 7, getBit(bits, 6));
        setFunction(8, 8, getBit(bits, 7));
        setFunction(7, 8, getBit(bits, 8));
        for (int i = 9; i < 15; i++) {
            setFunction(14 - i, 8, getBit(bits, i));
        }
        for (int i = 0; i < 8; i++) {
            setFunction(size - 1 - i, 8, getBit(bits, i));
        }
        for (int i = 8; i < 15; i++) {
            setFunction(8, size - 15 + i, getBit(bits, i));
        }
        setFunction(8, size - 8, true);
    }

    private void drawVersion() {
        if (version < 7) {
            return;
        }
        int remainder = version;
        for (int i = 0; i < 12; i++) {
            remainder = (remainder << 1) ^ ((remainder >>> 11) * 0x1F25);
        }
        int bits = (version << 12) | remainder;
        for (int i = 0; i < 18; i++) {
            boolean bit = getBit(bits, i);
            int a = size - 11 + i % 3;
            int b = i / 3;
            setFunction(a, b, bit);
            setFunction(b, a, bit);
        }
    }

    private static boolean getBit(int value, int index) {
        return ((value >>> index) & 1) != 0;
    }

    private void drawCodewords(byte[] data) {
        int bitIndex = 0;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) {
                right = 5;
            }
            for (int vertical = 0; vertical < size; vertical++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean upward = ((right + 1) & 2) == 0;
                    int y = upward ? size - 1 - vertical : vertical;
                    if (!isFunction[y][x] && bitIndex < data.length * 8) {
                        modules[y][x] = getBit(data[bitIndex >>> 3], 7 - (bitIndex & 7));
                        bitIndex++;
                    }
                }
            }
        }
    }

    private void applyMask(int mask) {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (!isFunction[y][x] && maskCondition(mask, x, y)) {
                    modules[y][x] = !modules[y][x];
                }
            }
        }
    }

    private static boolean maskCondition(int mask, int x, int y) {
        return switch (mask) {
            case 0 -> (x + y) % 2 == 0;
            case 1 -> y % 2 == 0;
            case 2 -> x % 3 == 0;
            case 3 -> (x + y) % 3 == 0;
            case 4 -> (x / 3 + y / 2) % 2 == 0;
            case 5 -> x * y % 2 + x * y % 3 == 0;
            case 6 -> (x * y % 2 + x * y % 3) % 2 == 0;
            default -> ((x + y) % 2 + x * y % 3) % 2 == 0;
        };
    }

    private void applyBestMask() {
        int bestMask = 0;
        int bestPenalty = Integer.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            applyMask(mask);
            drawFormatBits(mask);
            int penalty = computePenalty();
            if (penalty < bestPenalty) {
                bestPenalty = penalty;
                bestMask = mask;
            }
            applyMask(mask);
        }
        applyMask(bestMask);
        drawFormatBits(bestMask);
    }

    private int computePenalty() {
        int penalty = 0;
        int dark = 0;
        for (int y = 0; y < size; y++) {
            penalty += runPenalty(true, y);
            for (int x = 0; x < size; x++) {
                if (modules[y][x]) {
                    dark++;
                }
                if (x + 1 < size && y + 1 < size && modules[y][x] == modules[y][x + 1]
                        && modules[y][x] == modules[y + 1][x] && modules[y][x] == modules[y + 1][x + 1]) {
                    penalty += 3;
                }
            }
        }
        for (int x = 0; x < size; x++) {
            penalty += runPenalty(false, x);
        }
        int total = size * size;
        int steps = (int) Math.ceil(Math.abs(dark * 20 - total * 10) / (double) total) - 1;
        return penalty + Math.max(steps, 0) * 10;
    }

    // Штраф за длинные серии одного цвета и за шаблон, похожий на поисковый узор
    private int runPenalty(boolean isRow, int index) {
        int penalty = 0;
        int runLength = 1;
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < size; i++) {
            boolean current = isRow ? modules[index][i] : modules[i][index];
            line.append(current ? '1' : '0');
            if (i > 0) {
                boolean previous = isRow ? modules[index][i - 1] : modules[i - 1][index];
                if (current == previous) {
                    runLength++;
                    if (runLength == 5) {
                        penalty += 3;
                    } else if (runLength > 5) {
                        penalty++;
                    }
                } else {
                    runLength = 1;
                }
            }
        }
        String text = line.toString();
        for (int i = 0; i + 11 <= text.length(); i++) {
            String part = text.substring(i, i + 11);
            if (part.equals("10111010000") || part.equals("00001011101")) {
                penalty += 40;
            }
        }
        return penalty;
    }
}

package de.tradecyclefinder;

record FinderLayout(int center, int width, int controlsY, int columns, int pageSize) {
    static final int ROW_HEIGHT = 22;
    private static final int MAX_ROWS = 6;

    static FinderLayout forScreen(int width, int height) {
        int rows = Math.max(1, Math.min(MAX_ROWS, (height - 194) / ROW_HEIGHT));
        int columns = width < 360 ? 1 : 2;
        return new FinderLayout(width / 2, Math.min(420, width - 20), 60 + rows * ROW_HEIGHT, columns, rows * columns);
    }

    int x(int offset) {
        return center + Math.round(offset * width / 420.0f);
    }

    int span(int offset, int size) {
        return x(offset + size) - x(offset);
    }

    int pageCount(int items) {
        return Math.max(1, (items + pageSize - 1) / pageSize);
    }
}

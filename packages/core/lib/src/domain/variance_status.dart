/// Result of comparing a counted quantity with the expected quantity.
///
/// Used for Goods Receipt lines and Stocktake lines. Colour is never the only
/// signal: each status also has a [symbol] and a [label].
enum VarianceStatus {
  /// Fewer counted than expected (red, ▼).
  under('▼', 'Under'),

  /// Counted equals expected (green, ✓).
  match('✓', 'Match'),

  /// More counted than expected (purple, ▲).
  over('▲', 'Over');

  const VarianceStatus(this.symbol, this.label);

  final String symbol;
  final String label;

  /// Compares [counted] against [expected]. Negative values are invalid.
  static VarianceStatus of({required int expected, required int counted}) {
    if (expected < 0 || counted < 0) {
      throw ArgumentError(
        'Quantities cannot be negative '
        '(expected: $expected, counted: $counted)',
      );
    }
    if (counted < expected) return VarianceStatus.under;
    if (counted > expected) return VarianceStatus.over;
    return VarianceStatus.match;
  }

  /// Signed difference: positive means over, negative means under.
  static int difference({required int expected, required int counted}) =>
      counted - expected;

  /// Parses a stored name, for example from the database or the API.
  static VarianceStatus parse(String name) =>
      VarianceStatus.values.byName(name);
}

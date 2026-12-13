import 'package:bcds_core/bcds_core.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('VarianceStatus.of (TC-07 colour/variance status)', () {
    const cases = [
      // (expected, counted, status)
      (10, 0, VarianceStatus.under),
      (10, 9, VarianceStatus.under),
      (10, 10, VarianceStatus.match),
      (0, 0, VarianceStatus.match),
      (10, 11, VarianceStatus.over),
      (0, 3, VarianceStatus.over),
    ];

    for (final (expected, counted, status) in cases) {
      test('expected $expected, counted $counted -> ${status.name}', () {
        expect(VarianceStatus.of(expected: expected, counted: counted), status);
      });
    }

    test('rejects negative quantities', () {
      expect(
        () => VarianceStatus.of(expected: -1, counted: 0),
        throwsArgumentError,
      );
      expect(
        () => VarianceStatus.of(expected: 0, counted: -1),
        throwsArgumentError,
      );
    });

    test('difference is signed', () {
      expect(VarianceStatus.difference(expected: 10, counted: 7), -3);
      expect(VarianceStatus.difference(expected: 10, counted: 12), 2);
    });

    test('each status has a non-colour symbol and label', () {
      expect(VarianceStatus.under.symbol, '▼');
      expect(VarianceStatus.match.symbol, '✓');
      expect(VarianceStatus.over.symbol, '▲');
      for (final status in VarianceStatus.values) {
        expect(status.label, isNotEmpty);
        expect(VarianceStatus.parse(status.name), status);
      }
    });
  });

  group('StatusColors', () {
    test('maps statuses to red, green and purple', () {
      final colors = BcdsTheme.light().extension<StatusColors>()!;
      expect(colors.forStatus(VarianceStatus.under), BcdsColors.under);
      expect(colors.forStatus(VarianceStatus.match), BcdsColors.match);
      expect(colors.forStatus(VarianceStatus.over), BcdsColors.over);
    });

    test('high-contrast theme uses darker status colours', () {
      final colors = BcdsTheme.light(highContrast: true)
          .extension<StatusColors>()!;
      expect(colors.under, BcdsColors.underHighContrast);
      expect(colors.match, BcdsColors.matchHighContrast);
      expect(colors.over, BcdsColors.overHighContrast);
    });
  });
}

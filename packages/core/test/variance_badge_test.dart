import 'package:bcds_core/bcds_core.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

Widget _wrap(Widget child, {bool highContrast = false}) => MaterialApp(
  theme: BcdsTheme.light(highContrast: highContrast),
  home: Scaffold(body: Center(child: child)),
);

void main() {
  testWidgets('shows icon and text, not just colour', (tester) async {
    await tester.pumpWidget(
      _wrap(const VarianceBadge(status: VarianceStatus.over)),
    );

    expect(find.text('Over'), findsOneWidget);
    expect(find.byIcon(Icons.arrow_drop_up), findsOneWidget);
    expect(find.bySemanticsLabel('Status: Over'), findsOneWidget);
  });

  testWidgets('compact badge keeps the semantics label', (tester) async {
    await tester.pumpWidget(
      _wrap(const VarianceBadge(status: VarianceStatus.under, compact: true)),
    );

    expect(find.text('Under'), findsNothing);
    expect(find.bySemanticsLabel('Status: Under'), findsOneWidget);
  });

  testWidgets('buttons meet the 48 dp touch target', (tester) async {
    await tester.pumpWidget(
      _wrap(
        FilledButton(onPressed: () {}, child: const Text('OK')),
        highContrast: true,
      ),
    );

    final size = tester.getSize(find.byType(FilledButton));
    expect(size.height, greaterThanOrEqualTo(kMinTouchTarget));
    expect(size.width, greaterThanOrEqualTo(kMinTouchTarget));
    await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
    await expectLater(tester, meetsGuideline(textContrastGuideline));
  });
}

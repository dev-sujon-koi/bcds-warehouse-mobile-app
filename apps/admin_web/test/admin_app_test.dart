import 'package:bcds_wms_admin/main.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('admin portal starts on the landing page', (tester) async {
    await tester.pumpWidget(const ProviderScope(child: AdminApp()));
    await tester.pumpAndSettle();

    expect(find.text('BCDS WMS Admin'), findsOneWidget);
    expect(find.text('Admin portal'), findsOneWidget);
  });
}

import 'package:flutter_test/flutter_test.dart';

import 'package:crosshair_overlay/main.dart';

void main() {
  testWidgets('App renders', (WidgetTester tester) async {
    await tester.pumpWidget(const CrosshairApp());
    expect(find.text('准星助手'), findsWidgets);
  });
}

import 'package:flutter/material.dart';

import '../domain/variance_status.dart';

/// Brand colours. The primary blue follows the Phase 1 Figma styles.
abstract final class BcdsColors {
  static const Color primaryBlue = Color(0xFF1565C0);
  static const Color primaryBlueDark = Color(0xFF0D47A1);

  static const Color under = Color(0xFFC62828);
  static const Color match = Color(0xFF2E7D32);
  static const Color over = Color(0xFF6A1B9A);

  // Darker, higher-contrast variants (WCAG AA on white with large margin).
  static const Color underHighContrast = Color(0xFF8E0000);
  static const Color matchHighContrast = Color(0xFF003300);
  static const Color overHighContrast = Color(0xFF38006B);
}

/// Smallest touch target allowed on any control, in logical pixels (dp).
const double kMinTouchTarget = 48;

/// Variance colours, available through `Theme.of(context).extension`.
@immutable
class StatusColors extends ThemeExtension<StatusColors> {
  const StatusColors({
    required this.under,
    required this.match,
    required this.over,
  });

  final Color under;
  final Color match;
  final Color over;

  Color forStatus(VarianceStatus status) => switch (status) {
    VarianceStatus.under => under,
    VarianceStatus.match => match,
    VarianceStatus.over => over,
  };

  IconData iconFor(VarianceStatus status) => switch (status) {
    VarianceStatus.under => Icons.arrow_drop_down,
    VarianceStatus.match => Icons.check,
    VarianceStatus.over => Icons.arrow_drop_up,
  };

  static StatusColors of(BuildContext context) =>
      Theme.of(context).extension<StatusColors>()!;

  @override
  StatusColors copyWith({Color? under, Color? match, Color? over}) =>
      StatusColors(
        under: under ?? this.under,
        match: match ?? this.match,
        over: over ?? this.over,
      );

  @override
  StatusColors lerp(StatusColors? other, double t) {
    if (other == null) return this;
    return StatusColors(
      under: Color.lerp(under, other.under, t)!,
      match: Color.lerp(match, other.match, t)!,
      over: Color.lerp(over, other.over, t)!,
    );
  }
}

/// Builds the app theme. Shared by the handheld app and the admin portal.
abstract final class BcdsTheme {
  static ThemeData light({bool highContrast = false}) {
    final scheme = highContrast
        ? const ColorScheme.highContrastLight(
            primary: BcdsColors.primaryBlueDark,
          )
        : ColorScheme.fromSeed(
            seedColor: BcdsColors.primaryBlue,
            primary: BcdsColors.primaryBlue,
          );

    final status = highContrast
        ? const StatusColors(
            under: BcdsColors.underHighContrast,
            match: BcdsColors.matchHighContrast,
            over: BcdsColors.overHighContrast,
          )
        : const StatusColors(
            under: BcdsColors.under,
            match: BcdsColors.match,
            over: BcdsColors.over,
          );

    const minSize = Size(kMinTouchTarget, kMinTouchTarget);
    final borderSide = BorderSide(
      color: highContrast ? scheme.onSurface : scheme.outline,
      width: highContrast ? 2 : 1,
    );

    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      materialTapTargetSize: MaterialTapTargetSize.padded,
      visualDensity: VisualDensity.standard,
      extensions: [status],
      appBarTheme: AppBarTheme(
        backgroundColor: scheme.primary,
        foregroundColor: scheme.onPrimary,
        centerTitle: false,
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(minimumSize: minSize),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(minimumSize: minSize),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(minimumSize: minSize, side: borderSide),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(minimumSize: minSize),
      ),
      iconButtonTheme: IconButtonThemeData(
        style: IconButton.styleFrom(minimumSize: minSize),
      ),
      inputDecorationTheme: InputDecorationTheme(
        border: OutlineInputBorder(borderSide: borderSide),
        enabledBorder: OutlineInputBorder(borderSide: borderSide),
      ),
      cardTheme: CardThemeData(
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(12),
          side: highContrast ? borderSide : BorderSide.none,
        ),
      ),
    );
  }
}

import 'dart:convert';

class CrosshairSettings {
  final String style;
  final int color;
  final double size;
  final double opacity;
  final bool glowEnabled;
  final int glowStrength;

  const CrosshairSettings({
    this.style = CrosshairStyle.crossGap,
    this.color = defaultColor,
    this.size = 40,
    this.opacity = 1.0,
    this.glowEnabled = true,
    this.glowStrength = 40,
  });

  static const int defaultColor = 0xFF00FF9E;

  CrosshairSettings copyWith({
    String? style,
    int? color,
    double? size,
    double? opacity,
    bool? glowEnabled,
    int? glowStrength,
  }) {
    return CrosshairSettings(
      style: style ?? this.style,
      color: color ?? this.color,
      size: size ?? this.size,
      opacity: opacity ?? this.opacity,
      glowEnabled: glowEnabled ?? this.glowEnabled,
      glowStrength: glowStrength ?? this.glowStrength,
    );
  }

  factory CrosshairSettings.fromJsonString(String json) {
    final m = jsonDecode(json) as Map<String, dynamic>;
    return CrosshairSettings(
      style: (m['style'] as String?) ?? CrosshairStyle.crossGap,
      color: (m['color'] as num?)?.toInt() ?? defaultColor,
      size: (m['size'] as num?)?.toDouble() ?? 40,
      opacity: (m['opacity'] as num?)?.toDouble() ?? 1.0,
      glowEnabled: (m['glowEnabled'] as bool?) ?? true,
      glowStrength: (m['glowStrength'] as num?)?.toInt() ?? 40,
    );
  }

  String toJsonString() {
    return jsonEncode({
      'style': style,
      'color': color,
      'size': size,
      'opacity': opacity,
      'glowEnabled': glowEnabled,
      'glowStrength': glowStrength,
    });
  }
}

class CrosshairStyle {
  static const dot = 'DOT';
  static const cross = 'CROSS';
  static const crossGap = 'CROSS_GAP';
  static const tStyle = 'T_STYLE';
  static const circleDot = 'CIRCLE_DOT';
  static const circleCross = 'CIRCLE_CROSS';
  static const brackets = 'BRACKETS';
  static const diamond = 'DIAMOND';

  static const all = [
    dot,
    cross,
    crossGap,
    tStyle,
    circleDot,
    circleCross,
    brackets,
    diamond,
  ];

  static String label(String style) {
    switch (style) {
      case dot:
        return '实心点';
      case cross:
        return '实心十字';
      case crossGap:
        return '中空十字';
      case tStyle:
        return 'T 字型';
      case circleDot:
        return '圆环+点';
      case circleCross:
        return '圆环+十字';
      case brackets:
        return '四角括号';
      case diamond:
        return '菱形';
      default:
        return style;
    }
  }
}

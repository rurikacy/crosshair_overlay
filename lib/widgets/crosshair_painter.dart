import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../models/crosshair_settings.dart';

/// 与原生 CrosshairView 几何一致的准星绘制（用于设置页实时预览与样式网格）。
class CrosshairPainter extends CustomPainter {
  final CrosshairSettings settings;

  /// 尺寸缩放系数，预览容器过小时按比例缩小
  final double sizeScale;

  CrosshairPainter({required this.settings, this.sizeScale = 1.0});

  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);
    final base = settings.size * sizeScale;
    if (base <= 0) return;

    final alpha = (255 * settings.opacity).round().clamp(0, 255);
    final color = Color(settings.color).withAlpha(alpha);
    final glowR = settings.glowEnabled
        ? settings.glowStrength / 100 * 28 * sizeScale
        : 0.0;

    if (glowR > 0) {
      final glowPaint = _stylePaint(color, base)
        ..maskFilter = MaskFilter.blur(BlurStyle.normal, glowR);
      _drawShape(canvas, center, base, glowPaint);
    }

    _drawShape(canvas, center, base, _stylePaint(color, base));
  }

  Paint _stylePaint(Color color, double base) {
    return Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = math.max(2.0, base * 0.10)
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..isAntiAlias = true;
  }

  void _drawShape(Canvas c, Offset o, double s, Paint p) {
    switch (settings.style) {
      case CrosshairStyle.dot:
        _dot(c, o, s, p);
        break;
      case CrosshairStyle.cross:
        _cross(c, o, s, p);
        break;
      case CrosshairStyle.crossGap:
        _crossGap(c, o, s, p);
        break;
      case CrosshairStyle.tStyle:
        _t(c, o, s, p);
        break;
      case CrosshairStyle.circleDot:
        _circleDot(c, o, s, p);
        break;
      case CrosshairStyle.circleCross:
        _circleCross(c, o, s, p);
        break;
      case CrosshairStyle.brackets:
        _brackets(c, o, s, p);
        break;
      case CrosshairStyle.diamond:
        _diamond(c, o, s, p);
        break;
      default:
        _crossGap(c, o, s, p);
    }
  }

  void _dot(Canvas c, Offset o, double s, Paint p) {
    final fill = Paint.from(p)..style = PaintingStyle.fill;
    c.drawCircle(o, s * 0.10, fill);
  }

  void _cross(Canvas c, Offset o, double s, Paint p) {
    final fill = Paint.from(p)..style = PaintingStyle.fill;
    final t = p.strokeWidth;
    final half = s * 0.48;
    c.drawRect(Rect.fromCenter(center: o, width: t, height: half * 2), fill);
    c.drawRect(Rect.fromCenter(center: o, width: half * 2, height: t), fill);
  }

  void _crossGap(Canvas c, Offset o, double s, Paint p) {
    final len = s * 0.38;
    final gap = s * 0.26;
    final l = Offset(o.dx - len, o.dy), r = Offset(o.dx + len, o.dy);
    final u = Offset(o.dx, o.dy - len), d = Offset(o.dx, o.dy + len);
    final gL = Offset(o.dx - gap, o.dy), gR = Offset(o.dx + gap, o.dy);
    final gU = Offset(o.dx, o.dy - gap), gD = Offset(o.dx, o.dy + gap);
    c.drawLine(gR, r, p);
    c.drawLine(gL, l, p);
    c.drawLine(gD, d, p);
    c.drawLine(gU, u, p);
  }

  void _t(Canvas c, Offset o, double s, Paint p) {
    final half = s * 0.42;
    c.drawLine(Offset(o.dx - half, o.dy - half), Offset(o.dx + half, o.dy - half), p);
    c.drawLine(Offset(o.dx, o.dy - half), Offset(o.dx, o.dy + half), p);
  }

  void _circleDot(Canvas c, Offset o, double s, Paint p) {
    c.drawCircle(o, s * 0.42, p);
    final fill = Paint.from(p)..style = PaintingStyle.fill;
    c.drawCircle(o, s * 0.07, fill);
  }

  void _circleCross(Canvas c, Offset o, double s, Paint p) {
    c.drawCircle(o, s * 0.42, p);
    final len = s * 0.34;
    final gap = s * 0.10;
    final l = Offset(o.dx - len, o.dy), r = Offset(o.dx + len, o.dy);
    final u = Offset(o.dx, o.dy - len), d = Offset(o.dx, o.dy + len);
    final gL = Offset(o.dx - gap, o.dy), gR = Offset(o.dx + gap, o.dy);
    final gU = Offset(o.dx, o.dy - gap), gD = Offset(o.dx, o.dy + gap);
    c.drawLine(gR, r, p);
    c.drawLine(gL, l, p);
    c.drawLine(gD, d, p);
    c.drawLine(gU, u, p);
  }

  void _brackets(Canvas c, Offset o, double s, Paint p) {
    final r = s * 0.36;
    final arm = s * 0.16;
    final x = o.dx, y = o.dy;
    // 左上
    c.drawLine(Offset(x - r - arm, y - r), Offset(x - r, y - r), p);
    c.drawLine(Offset(x - r, y - r), Offset(x - r, y - r - arm), p);
    // 右上
    c.drawLine(Offset(x + r + arm, y - r), Offset(x + r, y - r), p);
    c.drawLine(Offset(x + r, y - r), Offset(x + r, y - r - arm), p);
    // 左下
    c.drawLine(Offset(x - r - arm, y + r), Offset(x - r, y + r), p);
    c.drawLine(Offset(x - r, y + r), Offset(x - r, y + r + arm), p);
    // 右下
    c.drawLine(Offset(x + r + arm, y + r), Offset(x + r, y + r), p);
    c.drawLine(Offset(x + r, y + r), Offset(x + r, y + r + arm), p);
  }

  void _diamond(Canvas c, Offset o, double s, Paint p) {
    final r = s * 0.44;
    final path = Path()
      ..moveTo(o.dx, o.dy - r)
      ..lineTo(o.dx + r, o.dy)
      ..lineTo(o.dx, o.dy + r)
      ..lineTo(o.dx - r, o.dy)
      ..close();
    c.drawPath(path, p);
  }

  @override
  bool shouldRepaint(covariant CrosshairPainter oldDelegate) {
    return oldDelegate.settings != settings || oldDelegate.sizeScale != sizeScale;
  }
}

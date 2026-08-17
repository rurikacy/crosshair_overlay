import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../controllers/settings_controller.dart';
import '../models/crosshair_settings.dart';
import '../widgets/crosshair_painter.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver {
  late final SettingsController _controller;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _controller = SettingsController();
    _controller.init();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _controller.dispose();
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _controller.refreshStatus();
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('准星助手')),
      body: ListenableBuilder(
        listenable: _controller,
        builder: (context, _) {
          return ListView(
            padding: const EdgeInsets.all(16),
            children: [
              _buildStatusCard(),
              const SizedBox(height: 12),
              _buildPreviewCard(),
              const SizedBox(height: 12),
              _buildStyleCard(),
              const SizedBox(height: 12),
              _buildColorCard(),
              const SizedBox(height: 12),
              _buildAppearanceCard(),
              const SizedBox(height: 12),
              _buildGlowCard(),
              const SizedBox(height: 12),
              _buildHelpCard(),
              const SizedBox(height: 24),
            ],
          );
        },
      ),
    );
  }

  // ---------- 状态与开关 ----------

  Widget _buildStatusCard() {
    final running = _controller.running == true;
    final granted = _controller.overlayPermissionGranted;
    final info = _controller.screenInfo;
    return _Card(
      title: '运行状态',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          if (!granted) ...[
            Row(
              children: [
                const Icon(Icons.warning_amber_rounded, color: Colors.orange),
                const SizedBox(width: 8),
                const Expanded(child: Text('需要「显示在其他应用上层」权限才能显示准星')),
                TextButton(
                  onPressed: () => _controller.requestPermission(),
                  child: const Text('去授权'),
                ),
              ],
            ),
            const SizedBox(height: 12),
          ],
          Row(
            children: [
              Icon(
                running ? Icons.circle : Icons.radio_button_unchecked,
                color: running ? Colors.greenAccent : Colors.white24,
                size: 20,
              ),
              const SizedBox(width: 8),
              Text(running ? '准星悬浮窗运行中' : '准星未开启'),
              const Spacer(),
              FilledButton.icon(
                onPressed: () => _controller.toggle(),
                icon: Icon(running ? Icons.stop : Icons.play_arrow),
                label: Text(running ? '关闭准星' : '开启准星'),
              ),
            ],
          ),
          if (info != null) ...[
            const Divider(height: 24),
            Row(
              children: [
                _InfoChip(
                  label: '分辨率',
                  value: '${info['width']!.round()} × ${info['height']!.round()}',
                ),
                const SizedBox(width: 8),
                _InfoChip(
                  label: '比例',
                  value: _formatRatio(info['aspectRatio']! as double),
                ),
                const SizedBox(width: 8),
                _InfoChip(label: '密度', value: '${info['density']}x'),
              ],
            ),
          ],
        ],
      ),
    );
  }

  String _formatRatio(double ratio) {
    final r = ratio.toStringAsFixed(3);
    if ((ratio - 1.5).abs() < 0.01) return '3:2 (平板)';
    if ((ratio - 2.1667).abs() < 0.01) return '19.5:9';
    if ((ratio - 2.2222).abs() < 0.01) return '20:9';
    return '1:$r';
  }

  // ---------- 预览 ----------

  Widget _buildPreviewCard() {
    final s = _controller.settings;
    final pScale = math.min(2.0, 180 / s.size);
    return _Card(
      title: '实时预览',
      child: SizedBox(
        height: 240,
        width: double.infinity,
        child: CustomPaint(
          painter: CrosshairPainter(settings: s, sizeScale: pScale),
          child: const SizedBox.expand(),
        ),
      ),
    );
  }

  // ---------- 样式 ----------

  Widget _buildStyleCard() {
    return _Card(
      title: '准星样式',
      child: GridView.count(
        crossAxisCount: 4,
        shrinkWrap: true,
        physics: const NeverScrollableScrollPhysics(),
        mainAxisSpacing: 12,
        crossAxisSpacing: 12,
        children: CrosshairStyle.all.map((style) {
          final selected = _controller.settings.style == style;
          final previewSettings =
              _controller.settings.copyWith(style: style, size: 40, opacity: 1);
          return InkWell(
            borderRadius: BorderRadius.circular(12),
            onTap: () => _controller
                .updateSettings(_controller.settings.copyWith(style: style)),
            child: Container(
              decoration: BoxDecoration(
                color: selected
                    ? Theme.of(context).colorScheme.primaryContainer
                    : Colors.white.withValues(alpha: 0.05),
                borderRadius: BorderRadius.circular(12),
                border: Border.all(
                  color: selected ? Theme.of(context).colorScheme.primary : Colors.white12,
                  width: selected ? 2 : 1,
                ),
              ),
              child: Column(
                children: [
                  Expanded(
                    child: CustomPaint(
                      painter: CrosshairPainter(settings: previewSettings, sizeScale: 0.7),
                    ),
                  ),
                  Padding(
                    padding: const EdgeInsets.only(bottom: 6),
                    child: Text(
                      CrosshairStyle.label(style),
                      style: TextStyle(
                        fontSize: 11,
                        color: selected
                            ? Theme.of(context).colorScheme.primary
                            : Colors.white70,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          );
        }).toList(),
      ),
    );
  }

  // ---------- 颜色 ----------

  static const _presetColors = [
    Color(0xFF00FF9E),
    Color(0xFFFF3B3B),
    Color(0xFF00D0FF),
    Color(0xFFFFD500),
    Color(0xFFFFFFFF),
    Color(0xFFFF6BFF),
    Color(0xFF00FF00),
    Color(0xFFFF7F00),
  ];

  Widget _buildColorCard() {
    final s = _controller.settings;
    final hsv = _colorToHsv(Color(s.color));
    return _Card(
      title: '准星颜色',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Wrap(
            spacing: 10,
            runSpacing: 10,
            children: _presetColors.map((c) {
              final selected = Color(s.color) == c;
              return GestureDetector(
                onTap: () => _controller
                    .updateSettings(s.copyWith(color: c.toARGB32())),
                child: Container(
                  width: 36,
                  height: 36,
                  decoration: BoxDecoration(
                    color: c,
                    shape: BoxShape.circle,
                    border: Border.all(
                      color: selected ? Colors.white : Colors.black38,
                      width: selected ? 3 : 1,
                    ),
                  ),
                  child: selected
                      ? const Icon(Icons.check, size: 18, color: Colors.black)
                      : null,
                ),
              );
            }).toList(),
          ),
          const SizedBox(height: 16),
          _HsvSlider(
            label: '色调 H',
            value: hsv[0],
            min: 0,
            max: 360,
            color: Color.lerp(Colors.white, Colors.primaries.first, 0.5)!,
            onChanged: (v) => _controller.updateSettings(
              s.copyWith(color: _hsvToColor(v, hsv[1], hsv[2]).toARGB32()),
            ),
          ),
          _HsvSlider(
            label: '饱和度 S',
            value: hsv[1] * 100,
            min: 0,
            max: 100,
            color: Colors.purpleAccent,
            onChanged: (v) => _controller.updateSettings(
              s.copyWith(color: _hsvToColor(hsv[0], v / 100, hsv[2]).toARGB32()),
            ),
          ),
          _HsvSlider(
            label: '明度 V',
            value: hsv[2] * 100,
            min: 0,
            max: 100,
            color: Colors.amber,
            onChanged: (v) => _controller.updateSettings(
              s.copyWith(color: _hsvToColor(hsv[0], hsv[1], v / 100).toARGB32()),
            ),
          ),
        ],
      ),
    );
  }

  // ---------- 外观 ----------

  Widget _buildAppearanceCard() {
    final s = _controller.settings;
    return _Card(
      title: '大小与透明度',
      child: Column(
        children: [
          Row(
            children: [
              const SizedBox(width: 40, child: Text('大小')),
              Expanded(
                child: Slider(
                  value: s.size,
                  min: 16,
                  max: 120,
                  label: '${s.size.round()} dp',
                  onChanged: (v) => _controller
                      .updateSettings(s.copyWith(size: v)),
                ),
              ),
              SizedBox(width: 42, child: Text('${s.size.round()} dp')),
            ],
          ),
          Row(
            children: [
              const SizedBox(width: 40, child: Text('透明')),
              Expanded(
                child: Slider(
                  value: s.opacity * 100,
                  min: 0,
                  max: 100,
                  label: '${(s.opacity * 100).round()}%',
                  onChanged: (v) => _controller
                      .updateSettings(s.copyWith(opacity: v / 100)),
                ),
              ),
              SizedBox(width: 42, child: Text('${(s.opacity * 100).round()}%')),
            ],
          ),
        ],
      ),
    );
  }

  // ---------- 发光 ----------

  Widget _buildGlowCard() {
    final s = _controller.settings;
    return _Card(
      title: '发光效果',
      child: Column(
        children: [
          SwitchListTile(
            contentPadding: EdgeInsets.zero,
            title: const Text('启用发光'),
            value: s.glowEnabled,
            onChanged: (v) => _controller
                .updateSettings(s.copyWith(glowEnabled: v)),
          ),
          Row(
            children: [
              const SizedBox(width: 40, child: Text('强度')),
              Expanded(
                child: Slider(
                  value: s.glowStrength.toDouble(),
                  min: 0,
                  max: 100,
                  label: '${s.glowStrength}',
                  onChanged: (v) => _controller.updateSettings(
                    s.copyWith(glowStrength: v.round()),
                  ),
                ),
              ),
              SizedBox(width: 42, child: Text('${s.glowStrength}')),
            ],
          ),
        ],
      ),
    );
  }

  // ---------- 帮助 ----------

  Widget _buildHelpCard() {
    return const _Card(
      title: '使用说明',
      child: Text(
        '1. 授权「显示在其他应用上层」权限\n'
        '2. 下拉状态栏，将「准星开关」磁贴添加到快捷开关\n'
        '3. 进入游戏后点磁贴或通知按钮开启准星\n'
        '4. 准星始终居中显示，触控会穿透到游戏\n'
        '5. 长按通知可停止服务',
        style: TextStyle(height: 1.8),
      ),
    );
  }

  // ---------- HSV 工具 ----------

  Color _hsvToColor(double h, double s, double v) {
    final hh = (h % 360) / 60.0;
    final i = hh.floor();
    final f = hh - i;
    final p = v * (1 - s);
    final q = v * (1 - f * s);
    final t = v * (1 - (1 - f) * s);
    double r, g, b;
    switch (i % 6) {
      case 0: r = v; g = t; b = p; break;
      case 1: r = q; g = v; b = p; break;
      case 2: r = p; g = v; b = t; break;
      case 3: r = p; g = q; b = v; break;
      case 4: r = t; g = p; b = v; break;
      default: r = v; g = p; b = q; break;
    }
    return Color.fromARGB(
      255,
      (r * 255).round(),
      (g * 255).round(),
      (b * 255).round(),
    );
  }

  List<double> _colorToHsv(Color color) {
    final r = color.r, g = color.g, b = color.b;
    final maxV = math.max(r, math.max(g, b));
    final minV = math.min(r, math.min(g, b));
    final d = maxV - minV;
    double h = 0;
    if (d != 0) {
      if (maxV == r) {
        h = 60 * (((g - b) / d) % 6);
      } else if (maxV == g) {
        h = 60 * ((b - r) / d + 2);
      } else {
        h = 60 * ((r - g) / d + 4);
      }
    }
    if (h < 0) h += 360;
    return [h, maxV == 0 ? 0.0 : d / maxV, maxV];
  }
}

// ---------- 通用组件 ----------

class _Card extends StatelessWidget {
  final String title;
  final Widget child;

  const _Card({required this.title, required this.child});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.05),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: Colors.white12),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: const TextStyle(fontSize: 14, fontWeight: FontWeight.bold),
          ),
          const SizedBox(height: 12),
          child,
        ],
      ),
    );
  }
}

class _InfoChip extends StatelessWidget {
  final String label;
  final String value;

  const _InfoChip({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.06),
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: Colors.white12),
      ),
      child: Text.rich(
        TextSpan(
          text: '$label  ',
          style: const TextStyle(color: Colors.white54, fontSize: 12),
          children: [TextSpan(text: value, style: const TextStyle(color: Colors.white))],
        ),
      ),
    );
  }
}

class _HsvSlider extends StatelessWidget {
  final String label;
  final double value;
  final double min;
  final double max;
  final Color color;
  final ValueChanged<double> onChanged;

  const _HsvSlider({
    required this.label,
    required this.value,
    required this.min,
    required this.max,
    required this.color,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        SizedBox(width: 56, child: Text(label)),
        Expanded(
          child: SliderTheme(
            data: SliderThemeData(activeTrackColor: color),
            child: Slider(
              value: value,
              min: min,
              max: max,
              onChanged: onChanged,
            ),
          ),
        ),
      ],
    );
  }
}

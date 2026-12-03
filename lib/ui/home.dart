import 'package:flutter/material.dart';
import 'package:permission_handler/permission_handler.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../bridge.dart';

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  final _pkgCtrl = TextEditingController();
  bool _busy = false;

  @override
  void initState() {
    super.initState();
    SharedPreferences.getInstance().then((sp) {
      _pkgCtrl.text = sp.getString('pkg') ?? '';
    });
  }

  Future<void> _go() async {
    final pkg = _pkgCtrl.text.trim();
    if (pkg.isEmpty) return _snack('اكتب اسم حزمة اللعبة أولاً');

    setState(() => _busy = true);
    try {
      final ov = await Permission.systemAlertWindow.request();
      if (!ov.isGranted) return _snack('فعّل صلاحية الظهور فوق التطبيقات');

      final accOn = await Bridge.isAccessibilityEnabled();
      if (!accOn) {
        _snack('فعّل خدمة Pool Aim من إعدادات Accessibility');
        await Bridge.openAccessibility();
        return;
      }

      final cap = await Bridge.requestCapture();
      if (!cap) return _snack('رفضت التقاط الشاشة');

      await Bridge.start();
      final sp = await SharedPreferences.getInstance();
      await sp.setString('pkg', pkg);

      final ok = await Bridge.launchGame(pkg);
      if (!ok) _snack('حزمة غير مثبّتة: $pkg');
    } catch (e) {
      _snack('خطأ: $e');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  void _snack(String m) => ScaffoldMessenger.of(context)
      .showSnackBar(SnackBar(content: Text(m)));

  @override
  void dispose() {
    _pkgCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext c) {
    return Directionality(
      textDirection: TextDirection.rtl,
      child: Scaffold(
        appBar: AppBar(title: const Text('Pool Aim')),
        body: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            TextField(
              controller: _pkgCtrl,
              textDirection: TextDirection.ltr,
              decoration: const InputDecoration(
                border: OutlineInputBorder(),
                labelText: 'حزمة اللعبة',
                hintText: 'com.example.pool',
              ),
            ),
            const SizedBox(height: 20),
            FilledButton.icon(
              onPressed: _busy ? null : _go,
              icon: const Icon(Icons.play_arrow),
              label: Padding(
                padding: const EdgeInsets.symmetric(vertical: 14),
                child: _busy
                    ? const SizedBox(
                        height: 20,
                        width: 20,
                        child: CircularProgressIndicator(strokeWidth: 2))
                    : const Text('افتح بلياردو',
                        style: TextStyle(fontSize: 16)),
              ),
            ),
            const SizedBox(height: 16),
            const Card(
              child: Padding(
                padding: EdgeInsets.all(12),
                child: Text(
                  'الخطوات:\n'
                  '1) صلاحية الظهور فوق التطبيقات\n'
                  '2) تفعيل خدمة Pool Aim من Accessibility\n'
                  '3) اضغط الزر واقبل التقاط الشاشة\n\n'
                  'سيتم رسم المسارات والخطوط على الشاشة.',
                  style: TextStyle(height: 1.7),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
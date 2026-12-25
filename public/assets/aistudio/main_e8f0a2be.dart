import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:google_fonts/google_fonts.dart';

void main() => runApp(const ExamWriterApp());

class ExamWriterApp extends StatelessWidget {
  const ExamWriterApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      title: 'كتابة وطباعة الأسئلة الامتحانية',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xff17365d)),
        useMaterial3: true,
        textTheme: GoogleFonts.cairoTextTheme(),
      ),
      home: const HomePage(),
    );
  }
}

class ExamItem {
  ExamItem({required this.id, required this.text, this.x = .08, this.y = .08,
    this.size = 18, this.bold = false, this.imagePath});
  final int id;
  String text;
  double x, y, size;
  bool bold;
  String? imagePath;
}

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  final items = <ExamItem>[
    ExamItem(id: 1, text: 'بسم الله الرحمن الرحيم', x: .22, y: .04, size: 19, bold: true),
    ExamItem(id: 2, text: 'أسئلة امتحان نصف السنة', x: .18, y: .12, size: 22, bold: true),
    ExamItem(id: 3, text: 'المادة: __________    الصف: __________', x: .08, y: .22, size: 16),
    ExamItem(id: 4, text: 'س1/ أجب عن الأسئلة الآتية:', x: .08, y: .34, size: 18, bold: true),
  ];
  int nextId = 5;
  int? selectedId;
  bool englishDigits = false;
  final picker = ImagePicker();

  ExamItem? get selected => items.where((e) => e.id == selectedId).firstOrNull;

  void addText() {
    final item = ExamItem(id: nextId++, text: 'اكتب السؤال هنا...', x: .08, y: .48);
    setState(() { items.add(item); selectedId = item.id; });
    editItem(item);
  }

  Future<void> addImage() async {
    final image = await picker.pickImage(source: ImageSource.gallery, imageQuality: 90);
    if (image == null) return;
    setState(() {
      final item = ExamItem(id: nextId++, text: '', x: .25, y: .55, imagePath: image.path);
      items.add(item); selectedId = item.id;
    });
  }

  Future<void> editItem(ExamItem item) async {
    final controller = TextEditingController(text: item.text);
    final result = await showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('تعديل النص'),
        content: TextField(controller: controller, maxLines: 5,
          textDirection: TextDirection.rtl, autofocus: true),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context), child: const Text('إلغاء')),
          FilledButton(onPressed: () => Navigator.pop(context, controller.text), child: const Text('حفظ')),
        ],
      ),
    );
    if (result != null) setState(() => item.text = result);
  }

  void addFraction() {
    final n = TextEditingController(text: englishDigits ? '3' : '٣');
    final d = TextEditingController(text: englishDigits ? '4' : '٤');
    showDialog(context: context, builder: (context) => AlertDialog(
      title: const Text('إدراج كسر'),
      content: Column(mainAxisSize: MainAxisSize.min, children: [
        TextField(controller: n, decoration: const InputDecoration(labelText: 'البسط')),
        TextField(controller: d, decoration: const InputDecoration(labelText: 'المقام')),
      ]),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('إلغاء')),
        FilledButton(onPressed: () {
          setState(() { items.add(ExamItem(id: nextId++, text: '${n.text}\\n──\\n${d.text}', x: .4, y: .65, size: 22)); });
          Navigator.pop(context);
        }, child: const Text('إدراج')),
      ],
    ));
  }

  void addAngle() {
    final c = TextEditingController(text: englishDigits ? '45' : '٤٥');
    showDialog(context: context, builder: (context) => AlertDialog(
      title: const Text('إدراج قياس زاوية'),
      content: TextField(controller: c, decoration: const InputDecoration(labelText: 'الدرجة')),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('إلغاء')),
        FilledButton(onPressed: () {
          setState(() => items.add(ExamItem(id: nextId++, text: '∠ ${c.text}°', x: .35, y: .7, size: 24)));
          Navigator.pop(context);
        }, child: const Text('إدراج')),
      ],
    ));
  }

  void addRoot() {
    final c = TextEditingController(text: englishDigits ? '144' : '١٤٤');
    showDialog(context: context, builder: (context) => AlertDialog(
      title: const Text('إدراج جذر تربيعي'),
      content: TextField(controller: c, decoration: const InputDecoration(labelText: 'العدد داخل الجذر')),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('إلغاء')),
        FilledButton(onPressed: () {
          setState(() => items.add(ExamItem(id: nextId++, text: '√${c.text}', x: .35, y: .76, size: 24)));
          Navigator.pop(context);
        }, child: const Text('إدراج')),
      ],
    ));
  }

  void addPage() {
    setState(() {
      items.add(ExamItem(id: nextId++, text: 'صفحة جديدة', x: .08, y: .08, size: 18, bold: true));
      selectedId = nextId - 1;
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('كتابة وطباعة الأسئلة الامتحانية', style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
        actions: [
          IconButton(tooltip: 'صفحة جديدة', onPressed: addPage, icon: const Icon(Icons.note_add_outlined)),
          PopupMenuButton<String>(
            onSelected: (v) {
              if (v == 'digits') setState(() => englishDigits = !englishDigits);
              if (v == 'about') showAboutDialog(context: context, applicationName: 'كتابة وطباعة الأسئلة الامتحانية', applicationVersion: 'نسخة أولية 0.1');
            },
            itemBuilder: (_) => [
              PopupMenuItem(value: 'digits', child: Text(englishDigits ? 'استخدام الأرقام العربية' : 'استخدام الأرقام الإنكليزية')),
              const PopupMenuItem(value: 'about', child: Text('حول التطبيق')),
            ],
          ),
        ],
      ),
      body: Column(children: [
        Material(
          color: Theme.of(context).colorScheme.surfaceContainerHighest,
          child: SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(children: [
              _tool(Icons.text_fields, 'نص', addText),
              _tool(Icons.image_outlined, 'صورة', addImage),
              _tool(Icons.functions, 'كسر', addFraction),
              _tool(Icons.change_history, 'زاوية', addAngle),
              _tool(Icons.square_root, 'جذر', addRoot),
              _tool(Icons.format_bold, 'غامق', () => setState(() { if (selected != null) selected!.bold = !selected!.bold; })),
              _tool(Icons.delete_outline, 'حذف', () => setState(() { items.removeWhere((e) => e.id == selectedId); selectedId = null; })),
            ]),
          ),
        ),
        Expanded(
          child: Container(color: const Color(0xffe8ebef), child: Center(
            child: AspectRatio(
              aspectRatio: 210 / 297,
              child: LayoutBuilder(builder: (context, constraints) => Container(
                margin: const EdgeInsets.all(8),
                decoration: BoxDecoration(color: Colors.white, border: Border.all(color: Colors.black87, width: 1.2),
                  boxShadow: const [BoxShadow(color: Colors.black12, blurRadius: 8, offset: Offset(0, 3))]),
                child: Stack(children: [
                  for (final item in items)
                    Positioned(
                      left: item.x * constraints.maxWidth,
                      top: item.y * constraints.maxHeight,
                      child: GestureDetector(
                        onTap: () => setState(() => selectedId = item.id),
                        onDoubleTap: () => item.imagePath == null ? editItem(item) : null,
                        onPanUpdate: (d) => setState(() {
                          item.x = (item.x + d.delta.dx / constraints.maxWidth).clamp(0.0, .85);
                          item.y = (item.y + d.delta.dy / constraints.maxHeight).clamp(0.0, .92);
                          selectedId = item.id;
                        }),
                        child: Container(
                          padding: const EdgeInsets.all(5),
                          decoration: BoxDecoration(
                            border: selectedId == item.id ? Border.all(color: Colors.blue, width: 1) : null,
                          ),
                          child: item.imagePath != null
                            ? Image.file(File(item.imagePath!), width: 105, height: 90, fit: BoxFit.contain)
                            : ConstrainedBox(
                                constraints: BoxConstraints(maxWidth: constraints.maxWidth * .78),
                                child: Text(item.text,
                                  textDirection: _direction(item.text),
                                  textAlign: TextAlign.start,
                                  style: TextStyle(fontSize: item.size, fontWeight: item.bold ? FontWeight.bold : FontWeight.normal, color: Colors.black, height: 1.35)),
                              ),
                        ),
                      ),
                    ),
                ]),
              )),
            ),
          )),
        ),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
          color: Theme.of(context).colorScheme.surface,
          child: Row(children: [
            const Icon(Icons.touch_app, size: 18),
            const SizedBox(width: 8),
            Expanded(child: Text(selected == null ? 'اختر عنصراً لتحريكه، واضغط مرتين على النص لتعديله.' : 'العنصر محدد: اسحبه لتغيير مكانه أو اضغط مرتين لتعديل النص.', style: const TextStyle(fontSize: 12))),
            Text('A4', style: TextStyle(color: Theme.of(context).colorScheme.primary, fontWeight: FontWeight.bold)),
          ]),
        ),
      ]),
      floatingActionButton: FloatingActionButton.extended(onPressed: addText, icon: const Icon(Icons.add), label: const Text('إضافة عنصر')),
    );
  }

  TextDirection _direction(String text) =>
      RegExp(r'[\u0600-\u06FF]').hasMatch(text) ? TextDirection.rtl : TextDirection.ltr;

  Widget _tool(IconData icon, String label, VoidCallback action) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 6),
    child: OutlinedButton.icon(onPressed: action, icon: Icon(icon, size: 18), label: Text(label)),
  );
}

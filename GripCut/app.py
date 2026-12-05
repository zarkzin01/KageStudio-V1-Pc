import os
import sys
import json
import shutil
import subprocess
import threading
import tkinter as tk
from tkinter import ttk, filedialog, messagebox

APP_NAME = "GripCut"
RATIOS = {"Original": None, "16:9": (16, 9), "9:16": (9, 16), "1:1": (1, 1), "4:5": (4, 5)}

def bundled_tool(name):
    base = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
    candidate = os.path.join(base, name + (".exe" if os.name == "nt" else ""))
    if os.path.isfile(candidate):
        return candidate
    return shutil.which(name)

def run_tool(args):
    creationflags = subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0
    return subprocess.run(args, capture_output=True, text=True, creationflags=creationflags)

def seconds(value):
    value = value.strip().replace(",", ".")
    if ":" not in value:
        return float(value or 0)
    parts = [float(x) for x in value.split(":")]
    if len(parts) == 2:
        return parts[0] * 60 + parts[1]
    if len(parts) == 3:
        return parts[0] * 3600 + parts[1] * 60 + parts[2]
    raise ValueError("Use segundos, MM:SS ou HH:MM:SS.")

def stamp(value):
    ms = int(round(value * 1000))
    h, rem = divmod(ms, 3600000)
    m, rem = divmod(rem, 60000)
    s, ms = divmod(rem, 1000)
    return f"{h:02}:{m:02}:{s:02}.{ms:03}"

class GripCutApp:
    def __init__(self, root):
        self.root = root
        self.root.title("GripCut — Editor de vídeo")
        self.root.geometry("900x650")
        self.root.minsize(760, 560)
        self.root.configure(bg="#111116")
        self.video = None
        self.duration = 0.0
        self.info = None
        self._style()
        self._ui()
        self.check_tools()

    def _style(self):
        style = ttk.Style()
        style.theme_use("clam")
        style.configure("TFrame", background="#17171e")
        style.configure("TLabel", background="#17171e", foreground="#eeeeF4", font=("Segoe UI", 10))
        style.configure("Title.TLabel", font=("Segoe UI", 23, "bold"), foreground="#ff4fa3")
        style.configure("Sub.TLabel", foreground="#aaaab7")
        style.configure("TButton", font=("Segoe UI", 10, "bold"), padding=9, background="#292934", foreground="white")
        style.map("TButton", background=[("active", "#414152")])
        style.configure("Accent.TButton", background="#e83e91", foreground="white")
        style.map("Accent.TButton", background=[("active", "#ff5eaa")])
        style.configure("TEntry", fieldbackground="#252530", foreground="white", padding=7)
        style.configure("TCombobox", fieldbackground="#252530", foreground="white", padding=6)
        style.configure("Horizontal.TProgressbar", troughcolor="#292934", background="#f04499")

    def _ui(self):
        outer = ttk.Frame(self.root, padding=22)
        outer.pack(fill="both", expand=True)
        ttk.Label(outer, text="GripCut", style="Title.TLabel").pack(anchor="w")
        ttk.Label(outer, text="EDITOR DE VÍDEO PARA WINDOWS", style="Sub.TLabel").pack(anchor="w", pady=(0, 18))

        top = ttk.Frame(outer, padding=16)
        top.pack(fill="x")
        self.file_label = ttk.Label(top, text="Nenhum vídeo selecionado", style="Sub.TLabel")
        self.file_label.pack(side="left", fill="x", expand=True)
        ttk.Button(top, text="＋  Importar vídeo", style="Accent.TButton", command=self.open_video).pack(side="right")

        details = ttk.Frame(outer, padding=16)
        details.pack(fill="x", pady=12)
        self.details_label = ttk.Label(details, text="Importe um vídeo para começar.")
        self.details_label.pack(anchor="w")
        ttk.Button(details, text="▶  Pré-visualizar", command=self.preview).pack(anchor="w", pady=(12, 0))

        edit = ttk.Frame(outer, padding=16)
        edit.pack(fill="x")
        ttk.Label(edit, text="CORTE DO VÍDEO", font=("Segoe UI", 12, "bold")).grid(row=0, column=0, columnspan=4, sticky="w", pady=(0, 12))
        ttk.Label(edit, text="Início (HH:MM:SS ou segundos)").grid(row=1, column=0, sticky="w")
        ttk.Label(edit, text="Fim (HH:MM:SS ou segundos)").grid(row=1, column=2, sticky="w", padx=(18, 0))
        self.start_var = tk.StringVar(value="0")
        self.end_var = tk.StringVar(value="0")
        ttk.Entry(edit, textvariable=self.start_var, width=18).grid(row=2, column=0, sticky="ew", pady=6)
        ttk.Entry(edit, textvariable=self.end_var, width=18).grid(row=2, column=2, sticky="ew", padx=(18, 0), pady=6)
        edit.columnconfigure(0, weight=1)
        edit.columnconfigure(2, weight=1)

        crop = ttk.Frame(outer, padding=16)
        crop.pack(fill="x", pady=12)
        ttk.Label(crop, text="RECORTE CENTRAL", font=("Segoe UI", 12, "bold")).pack(anchor="w")
        self.ratio_var = tk.StringVar(value="Original")
        ttk.Combobox(crop, textvariable=self.ratio_var, values=list(RATIOS), state="readonly", width=18).pack(anchor="w", pady=(10, 0))
        ttk.Label(crop, text="O recorte é centralizado automaticamente. Escolha Original para manter o quadro.", style="Sub.TLabel").pack(anchor="w", pady=(8, 0))

        bottom = ttk.Frame(outer, padding=(16, 12))
        bottom.pack(fill="x", side="bottom")
        self.status = tk.StringVar(value="Pronto")
        ttk.Label(bottom, textvariable=self.status, style="Sub.TLabel").pack(anchor="w", pady=(0, 8))
        self.progress = ttk.Progressbar(bottom, mode="determinate", maximum=100)
        self.progress.pack(fill="x", pady=(0, 12))
        self.export_btn = ttk.Button(bottom, text="EXPORTAR VÍDEO MP4", style="Accent.TButton", command=self.export_video)
        self.export_btn.pack(fill="x")

    def check_tools(self):
        if not bundled_tool("ffmpeg") or not bundled_tool("ffprobe"):
            self.status.set("FFmpeg não encontrado. Use o executável compilado ou instale FFmpeg no PATH.")

    def open_video(self):
        path = filedialog.askopenfilename(filetypes=[("Vídeos", "*.mp4 *.mov *.mkv *.avi *.webm"), ("Todos os arquivos", "*.*")])
        if not path:
            return
        self.video = path
        self.status.set("Lendo informações do vídeo…")
        threading.Thread(target=self._probe, daemon=True).start()

    def _probe(self):
        result = run_tool([bundled_tool("ffprobe"), "-v", "error", "-show_entries", "format=duration:stream=width,height,codec_type", "-of", "json", self.video])
        if result.returncode != 0:
            self.root.after(0, lambda: messagebox.showerror("GripCut", result.stderr[-1800:] or "Não foi possível abrir este vídeo."))
            self.root.after(0, lambda: self.status.set("Falha ao ler o vídeo."))
            return
        try:
            data = json.loads(result.stdout)
            duration = float(data.get("format", {}).get("duration", 0))
            stream = next(s for s in data.get("streams", []) if s.get("codec_type") == "video")
            self.duration = duration
            self.info = stream
            self.root.after(0, self._show_video)
        except Exception as exc:
            self.root.after(0, lambda: messagebox.showerror("GripCut", str(exc)))

    def _show_video(self):
        self.file_label.configure(text=os.path.basename(self.video))
        self.details_label.configure(text=f"Duração: {stamp(self.duration)}    •    Resolução: {self.info.get('width')} × {self.info.get('height')}")
        self.start_var.set("0")
        self.end_var.set(f"{self.duration:.3f}")
        self.status.set("Vídeo carregado. Ajuste o corte e exporte.")

    def preview(self):
        if not self.video:
            messagebox.showinfo("GripCut", "Importe um vídeo primeiro.")
            return
        try:
            os.startfile(self.video)
        except Exception as exc:
            messagebox.showerror("GripCut", str(exc))

    def export_video(self):
        if not self.video:
            messagebox.showinfo("GripCut", "Importe um vídeo primeiro.")
            return
        try:
            start = seconds(self.start_var.get())
            end = seconds(self.end_var.get())
            if start < 0 or end <= start or end > self.duration + 0.05:
                raise ValueError("Confira os tempos: o fim precisa ser maior que o início e não pode passar da duração.")
        except Exception as exc:
            messagebox.showerror("GripCut", str(exc))
            return
        output = filedialog.asksaveasfilename(defaultextension=".mp4", initialfile="GripCut_export.mp4", filetypes=[("Vídeo MP4", "*.mp4")])
        if not output:
            return
        self.export_btn.configure(state="disabled")
        self.status.set("Exportando…")
        self.progress.configure(mode="indeterminate")
        self.progress.start(12)
        threading.Thread(target=self._export, args=(start, end, output), daemon=True).start()

    def _export(self, start, end, output):
        args = [bundled_tool("ffmpeg"), "-y", "-ss", str(start), "-i", self.video, "-t", str(end-start)]
        ratio = RATIOS[self.ratio_var.get()]
        if ratio:
            w, h = self.info["width"], self.info["height"]
            rw, rh = ratio
            if w / h > rw / rh:
                cw, ch = int(h * rw / rh), h
            else:
                cw, ch = w, int(w * rh / rw)
            cw -= cw % 2
            ch -= ch % 2
            args += ["-vf", f"crop={cw}:{ch}"]
        args += ["-c:v", "libx264", "-preset", "medium", "-crf", "20", "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", output]
        result = run_tool(args)
        def done():
            self.progress.stop()
            self.progress.configure(mode="determinate", value=0)
            self.export_btn.configure(state="normal")
            if result.returncode == 0:
                self.status.set("Exportação concluída!")
                messagebox.showinfo("GripCut", f"Vídeo exportado com sucesso:\n{output}")
            else:
                self.status.set("Falha na exportação.")
                messagebox.showerror("Erro na exportação", result.stderr[-2500:] or "O FFmpeg não conseguiu exportar o vídeo.")
        self.root.after(0, done)

if __name__ == "__main__":
    root = tk.Tk()
    GripCutApp(root)
    root.mainloop()

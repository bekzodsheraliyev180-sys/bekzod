package com.example.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.MakerProject
import com.example.model.ProjectType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object HtmlExportEngine {

    fun copyShareCode(context: Context, code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("O'yinMaker Kodi", code))
    }

    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareLinkText(context: Context, project: MakerProject) {
        val typeLabel = project.projectType.labelUz.lowercase()
        val message = buildString {
            append("Men O'yinMaker'da o'zimning ")
            append(typeLabel)
            append(" loyihamni yaratdim!\n\n")
            append("📌 ")
            append(project.title)
            if (project.description.isNotBlank()) {
                append("\n")
                append(project.description)
            }
            append("\n\n🔑 Ochish kodi: ")
            append(project.shareCode)
            append("\n🔗 Havola: oyinmaker://open?code=")
            append(project.shareCode)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, project.title)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(intent, "Telegram yoki ilova orqali ulashish"))
    }

    fun exportAndShareHtml(context: Context, project: MakerProject): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = project.title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "oyinmaker_loyiha" }
                .take(36)
            val file = File(exportDir, "${safeName}_${project.shareCode}.html")
            file.writeText(buildStandaloneHtml(project), Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${project.title} — O'yinMaker")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Men O'yinMaker'da \"${project.title}\" loyihasini yaratdim! Faylni bosib brauzerda oching."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "HTML faylni Telegramga yuborish")
            )
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun safeJsonForScript(obj: JSONObject): String =
        obj.toString()
            .replace("</", "<\\/")
            .replace("\u2028", "\\u2028")
            .replace("\u2029", "\\u2029")

    fun buildStandaloneHtml(project: MakerProject): String {
        val theme = project.theme
        val safeCover = project.coverImageData
            ?.takeIf { it.startsWith("data:image/jpeg;base64,") || it.startsWith("data:image/png;base64,") }
            .orEmpty()

        val questionsArr = JSONArray().apply {
            project.quizQuestions.forEach { q ->
                put(JSONObject().apply {
                    put("prompt", q.prompt)
                    put("options", JSONArray(q.options))
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                })
            }
        }

        val productsArr = JSONArray().apply {
            project.shopProducts.forEach { p ->
                put(JSONObject().apply {
                    put("name", p.name)
                    put("price", p.price)
                    put("description", p.description)
                    put("emoji", p.emoji)
                })
            }
        }

        val dataJson = JSONObject().apply {
            put("type", project.projectType.name)
            put("title", project.title)
            put("description", project.description)
            put("authorName", project.authorName.ifBlank { "Ijodkor" })
            put("shareCode", project.shareCode)
            put("coverEmoji", project.coverEmoji)
            put("coverImage", safeCover)
            put("quizQuestions", questionsArr)
            put("quizTimerSeconds", project.quizTimerSeconds)
            put("quizShuffle", project.quizShuffle)
            put("quizPointsPerCorrect", project.quizPointsPerCorrect)
            put("shopCurrency", project.shopCurrency)
            put("shopContact", project.shopContact)
            put("shopButtonLabel", project.shopButtonLabel)
            put("shopProducts", productsArr)
        }

        val escapedTitle = escapeHtml(project.title.ifBlank { "O'yinMaker Loyihasi" })
        val payloadLiteral = safeJsonForScript(dataJson)

        val scriptBody = if (project.projectType == ProjectType.QUIZ) {
            QUIZ_JS
        } else {
            SHOP_JS
        }

        return """
<!DOCTYPE html>
<html lang="uz">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>$escapedTitle — O'yinMaker</title>
<style>
  :root {
    --primary: ${theme.primaryHex};
    --soft: ${theme.softHex};
    --bg: #F8F9FB;
    --surface: #FFFFFF;
    --text: #111827;
    --muted: #6B7280;
    --border: #E5E7EB;
    --ok: #16A34A;
    --ok-soft: #DCFCE7;
    --err: #DC2626;
    --err-soft: #FEE2E2;
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.5;
    padding: 20px 16px 48px;
  }
  .container { max-width: 560px; margin: 0 auto; }
  .card {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 20px;
    padding: 20px;
    margin-bottom: 16px;
  }
  .hero { text-align: center; padding: 24px 20px; }
  .cover-img {
    width: 100%; max-height: 220px; object-fit: cover;
    border-radius: 16px; margin-bottom: 16px; border: 1px solid var(--border);
  }
  .cover-emoji {
    display: inline-flex; align-items: center; justify-content: center;
    width: 72px; height: 72px; border-radius: 20px; background: var(--soft);
    font-size: 36px; margin-bottom: 12px;
  }
  h1 { font-size: 24px; font-weight: 800; letter-spacing: -0.02em; margin-bottom: 6px; }
  h2 { font-size: 18px; font-weight: 700; margin-bottom: 10px; }
  .muted { color: var(--muted); font-size: 14px; }
  .badge {
    display: inline-block; padding: 4px 10px; border-radius: 999px;
    background: var(--soft); color: var(--primary); font-size: 12px; font-weight: 700;
    margin-bottom: 12px;
  }
  .btn {
    width: 100%; border: none; border-radius: 14px; padding: 14px 18px;
    font-size: 15px; font-weight: 700; cursor: pointer;
    background: var(--primary); color: #FFF; transition: opacity 0.15s;
  }
  .btn:active { opacity: 0.85; }
  .btn-soft { background: var(--soft); color: var(--primary); }
  .progress { height: 8px; background: var(--border); border-radius: 999px; overflow: hidden; margin-bottom: 16px; }
  .progress-bar { height: 100%; background: var(--primary); transition: width 0.25s; }
  .row { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-bottom: 12px; }
  .option {
    width: 100%; text-align: left; border: 1.5px solid var(--border);
    background: var(--surface); border-radius: 14px; padding: 14px 16px;
    font-size: 15px; font-weight: 600; color: var(--text); cursor: pointer;
    margin-bottom: 10px; transition: border-color 0.15s, background 0.15s;
  }
  .option.correct { border-color: var(--ok); background: var(--ok-soft); color: #14532D; }
  .option.wrong { border-color: var(--err); background: var(--err-soft); color: #7F1D1D; }
  .product { display: flex; gap: 14px; align-items: center; }
  .p-emoji {
    width: 56px; height: 56px; border-radius: 14px; background: var(--soft);
    display: flex; align-items: center; justify-content: center; font-size: 28px; flex-shrink: 0;
  }
  .p-info { flex: 1; min-width: 0; }
  .p-price { color: var(--primary); font-weight: 800; font-size: 15px; margin-top: 4px; }
  .qty { display: flex; align-items: center; gap: 8px; }
  .qty button {
    width: 36px; height: 36px; border-radius: 10px; border: 1px solid var(--border);
    background: var(--surface); font-size: 18px; font-weight: 700; cursor: pointer; color: var(--text);
  }
  .qty span { min-width: 20px; text-align: center; font-weight: 700; }
  .summary-box {
    position: sticky; bottom: 12px; background: var(--surface);
    border: 1.5px solid var(--primary); border-radius: 18px; padding: 16px;
    box-shadow: 0 10px 28px rgba(17,24,39,0.08);
  }
  .explanation {
    padding: 12px 14px; border-radius: 12px; background: var(--soft);
    font-size: 14px; margin: 12px 0;
  }
  .footer { text-align: center; font-size: 12px; color: var(--muted); margin-top: 24px; }
</style>
</head>
<body>
  <div class="container" id="app"></div>
  <div class="footer">O'yinMaker orqali yaratilgan • Kod: <strong id="footerCode"></strong></div>
  <script>
    const DATA = $payloadLiteral;
    document.getElementById("footerCode").textContent = DATA.shareCode || "";
    function el(tag, cls, text) {
      const node = document.createElement(tag);
      if (cls) node.className = cls;
      if (text !== undefined && text !== null) node.textContent = text;
      return node;
    }
    function buildHeader(badgeText) {
      const card = el("div", "card hero");
      card.appendChild(el("div", "badge", badgeText));
      if (DATA.coverImage) {
        const img = document.createElement("img");
        img.className = "cover-img";
        img.src = DATA.coverImage;
        img.alt = DATA.title || "";
        card.appendChild(img);
      } else {
        card.appendChild(el("div", "cover-emoji", DATA.coverEmoji || "🎯"));
      }
      card.appendChild(el("h1", "", DATA.title || "O'yinMaker"));
      if (DATA.description) card.appendChild(el("p", "muted", DATA.description));
      card.appendChild(el("p", "muted", "Muallif: " + (DATA.authorName || "Ijodkor")));
      return card;
    }
    $scriptBody
  </script>
</body>
</html>
        """.trimIndent()
    }

    private const val QUIZ_JS = """
      const app = document.getElementById("app");
      let questions = [];
      let index = 0;
      let score = 0;
      let correctCount = 0;
      let locked = false;
      let timerId = null;
      let remaining = 0;

      function clearTimer() {
        if (timerId) { clearInterval(timerId); timerId = null; }
      }

      function renderStart() {
        clearTimer();
        app.textContent = "";
        app.appendChild(buildHeader("Viktorina • " + DATA.quizQuestions.length + " ta savol"));
        const info = el("div", "card");
        const meta = el("p", "muted",
          "Har bir to'g'ri javob: " + DATA.quizPointsPerCorrect + " ball" +
          (DATA.quizTimerSeconds > 0 ? " • Taymer: " + DATA.quizTimerSeconds + " soniya" : " • Vaqt cheklovsiz")
        );
        meta.style.marginBottom = "16px";
        info.appendChild(meta);
        const startBtn = el("button", "btn", "O'yinni boshlash");
        startBtn.onclick = startQuiz;
        info.appendChild(startBtn);
        app.appendChild(info);
      }

      function startQuiz() {
        questions = DATA.quizQuestions.slice();
        if (DATA.quizShuffle) {
          for (let i = questions.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            const tmp = questions[i]; questions[i] = questions[j]; questions[j] = tmp;
          }
        }
        index = 0; score = 0; correctCount = 0;
        renderQuestion();
      }

      function renderQuestion() {
        clearTimer();
        locked = false;
        app.textContent = "";
        if (index >= questions.length) { renderResult(); return; }
        const q = questions[index];
        const card = el("div", "card");

        const prog = el("div", "progress");
        const bar = el("div", "progress-bar");
        bar.style.width = ((index / questions.length) * 100) + "%";
        prog.appendChild(bar);
        card.appendChild(prog);

        const top = el("div", "row");
        top.appendChild(el("span", "muted", (index + 1) + " / " + questions.length + "-savol"));
        const timerEl = el("strong", "", DATA.quizTimerSeconds > 0 ? (DATA.quizTimerSeconds + "s") : "");
        top.appendChild(timerEl);
        card.appendChild(top);

        card.appendChild(el("h2", "", q.prompt));

        const explainBox = el("div", "explanation");
        explainBox.style.display = "none";
        const nextBtn = el("button", "btn", index + 1 < questions.length ? "Keyingi savol" : "Natijani ko'rish");
        nextBtn.style.display = "none";
        nextBtn.onclick = () => { index++; renderQuestion(); };

        const buttons = [];
        function finishAnswer(picked) {
          if (locked) return;
          locked = true;
          clearTimer();
          buttons.forEach((b, idx) => {
            if (idx === q.correctIndex) b.classList.add("correct");
            else if (idx === picked) b.classList.add("wrong");
          });
          if (picked === q.correctIndex) {
            correctCount++;
            score += Number(DATA.quizPointsPerCorrect || 10);
          }
          if (q.explanation) {
            explainBox.textContent = q.explanation;
            explainBox.style.display = "block";
          }
          nextBtn.style.display = "block";
        }

        (q.options || []).forEach((optText, idx) => {
          const btn = el("button", "option", optText);
          btn.onclick = () => finishAnswer(idx);
          buttons.push(btn);
          card.appendChild(btn);
        });

        card.appendChild(explainBox);
        card.appendChild(nextBtn);
        app.appendChild(card);

        if (DATA.quizTimerSeconds > 0) {
          remaining = Number(DATA.quizTimerSeconds);
          timerId = setInterval(() => {
            remaining--;
            timerEl.textContent = Math.max(0, remaining) + "s";
            if (remaining <= 0) { finishAnswer(-1); }
          }, 1000);
        }
      }

      function renderResult() {
        app.textContent = "";
        const card = el("div", "card hero");
        const total = Math.max(1, questions.length);
        const pct = Math.round((correctCount / total) * 100);
        card.appendChild(el("div", "cover-emoji", pct >= 70 ? "🏆" : "👏"));
        card.appendChild(el("h1", "", score + " ball"));
        card.appendChild(el("p", "muted", correctCount + " / " + questions.length + " to'g'ri (" + pct + "%)"));
        const space = el("div");
        space.style.height = "18px";
        card.appendChild(space);
        const replay = el("button", "btn", "Qayta o'ynash");
        replay.onclick = startQuiz;
        card.appendChild(replay);
        app.appendChild(card);
      }

      renderStart();
    """

    private const val SHOP_JS = """
      const app = document.getElementById("app");
      const cart = {};

      function formatPrice(val) {
        return Number(val || 0).toString().replace(/\B(?=(\d{3})+(?!\d))/g, " ") + " " + (DATA.shopCurrency || "so'm");
      }

      function render() {
        app.textContent = "";
        app.appendChild(buildHeader("Mini do'kon"));

        (DATA.shopProducts || []).forEach((p, idx) => {
          const card = el("div", "card product");
          card.appendChild(el("div", "p-emoji", p.emoji || "📦"));
          const info = el("div", "p-info");
          info.appendChild(el("strong", "", p.name));
          if (p.description) info.appendChild(el("div", "muted", p.description));
          info.appendChild(el("div", "p-price", formatPrice(p.price)));
          card.appendChild(info);

          const qty = el("div", "qty");
          const minus = el("button", "", "−");
          const count = cart[idx] || 0;
          minus.onclick = () => { if (count > 0) { cart[idx] = count - 1; render(); } };
          const label = el("span", "", String(count));
          const plus = el("button", "", "+");
          plus.onclick = () => { cart[idx] = count + 1; render(); };
          qty.appendChild(minus); qty.appendChild(label); qty.appendChild(plus);
          card.appendChild(qty);
          app.appendChild(card);
        });

        let totalCount = 0;
        let totalSum = 0;
        const lines = [];
        (DATA.shopProducts || []).forEach((p, idx) => {
          const c = cart[idx] || 0;
          if (c > 0) {
            totalCount += c;
            totalSum += c * Number(p.price || 0);
            lines.push("• " + p.name + " × " + c + " = " + formatPrice(c * Number(p.price || 0)));
          }
        });

        if (totalCount > 0) {
          const box = el("div", "summary-box");
          const row = el("div", "row");
          row.appendChild(el("span", "muted", "Tanlangan: " + totalCount + " dona"));
          row.appendChild(el("strong", "", formatPrice(totalSum)));
          box.appendChild(row);
          const orderBtn = el("button", "btn", DATA.shopButtonLabel || "Buyurtma berish");
          orderBtn.onclick = () => {
            const msg = "Assalomu alaykum! Buyurtmam (" + DATA.title + "):\n" + lines.join("\n") + "\nJami: " + formatPrice(totalSum);
            const handle = (DATA.shopContact || "").trim().replace(/^@/, "");
            if (navigator.clipboard && navigator.clipboard.writeText) {
              navigator.clipboard.writeText(msg).catch(() => {});
            }
            if (handle && /^[a-zA-Z0-9_]{3,}$/.test(handle)) {
              window.open("https://t.me/" + handle + "?text=" + encodeURIComponent(msg), "_blank");
            } else {
              alert(msg + "\n\n(Matn nusxalandi!)");
            }
          };
          box.appendChild(orderBtn);
          app.appendChild(box);
        }
      }

      render();
    """
}

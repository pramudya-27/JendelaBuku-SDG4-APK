package com.itpln.jendelabuku.activities

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.model.BookModel

class QuizActivity : AppCompatActivity() {

    private lateinit var tvQuestionNumber: TextView
    private lateinit var tvQuestionText: TextView
    private lateinit var radioGroup: RadioGroup
    private lateinit var rbA: RadioButton
    private lateinit var rbB: RadioButton
    private lateinit var rbC: RadioButton
    private lateinit var rbD: RadioButton
    private lateinit var btnSubmit: Button

    private lateinit var book: BookModel
    private var currentQuestionIndex = 0
    private var score = 0
    private val totalQuestions = 5

    // Model Data Soal
    data class Question(
        val text: String,
        val options: List<String>,
        val correctAnswer: String
    )
    private val questionList = ArrayList<Question>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        if (intent.hasExtra("BOOK_DATA")) {
            book = intent.getSerializableExtra("BOOK_DATA") as BookModel
        } else {
            finish()
            return
        }

        initViews()
        generateSmartQuestions()
        displayQuestion()

        btnSubmit.setOnClickListener {
            checkAnswer()
        }
    }

    private fun initViews() {
        tvQuestionNumber = findViewById(R.id.tvQuestionNumber)
        tvQuestionText = findViewById(R.id.tvQuestionText)
        radioGroup = findViewById(R.id.radioGroup)
        rbA = findViewById(R.id.rbOptionA)
        rbB = findViewById(R.id.rbOptionB)
        rbC = findViewById(R.id.rbOptionC)
        rbD = findViewById(R.id.rbOptionD)
        btnSubmit = findViewById(R.id.btnSubmitAnswer)
    }

    private fun generateSmartQuestions() {
        questionList.clear()
        questionList.add(createTitleQuestion())
        questionList.add(createAuthorQuestion())
        questionList.add(extractTopicFromSummary() ?: createRandomWordQuestion())
        questionList.add(extractLanguageFromSummary() ?: createRandomWordQuestion())
        questionList.add(createClozeTestQuestion())

        while (questionList.size < 5) {
            questionList.add(createRandomWordQuestion())
        }
    }

    private fun createTitleQuestion(): Question {
        val distractors = listOf("Laskar Pelangi", "Harry Potter", "Bumi Manusia").shuffled()
        val options = (distractors + book.title).shuffled()
        return Question("Apa judul buku ini?", options, book.title)
    }

    private fun createAuthorQuestion(): Question {
        val distractors = listOf("Tere Liye", "Andrea Hirata", "J.K. Rowling").shuffled()
        val options = (distractors + book.author).shuffled()
        return Question("Siapakah penulis buku ini?", options, book.author)
    }

    private fun extractTopicFromSummary(): Question? {
        val regex = "(?i)(?:topik|genre)[:\\s]+([a-zA-Z0-9\\s,]+)".toRegex()
        val match = regex.find(book.summary)
        return if (match != null) {
            val real = match.groupValues[1].substringBefore(".").trim()
            val fakes = listOf("Kuliner", "Olahraga", "Sejarah").shuffled()
            Question("Topik utama buku ini adalah?", (fakes + real).shuffled(), real)
        } else null
    }

    private fun extractLanguageFromSummary(): Question? {
        val regex = "(?i)bahasa\\s+([a-zA-Z]+)".toRegex()
        val match = regex.find(book.summary)
        return if (match != null) {
            val real = match.groupValues[1].trim().uppercase()
            val fakes = listOf("JERMAN", "RUSIA", "ARAB").shuffled()
            Question("Bahasa buku ini?", (fakes + real).shuffled(), real)
        } else null
    }

    private fun createClozeTestQuestion(): Question {
        val words = book.summary.split(" ").filter { it.length > 5 }
        if (words.isNotEmpty()) {
            val target = words.random().replace(Regex("[^A-Za-z]"), "")
            val q = book.summary.replace(target, "_______", true)
            val text = if (q.length > 100) "..." + q.takeLast(100) else q
            val fakes = listOf("Digital", "Populer", "Misteri").shuffled()
            return Question("Lengkapi: \"$text\"", (fakes + target).shuffled(), target)
        }
        return createRandomWordQuestion()
    }

    private fun createRandomWordQuestion(): Question {
        return Question("Sudah baca sampai habis?", listOf("Sudah", "Belum", "Sedikit", "Lupa"), "Sudah")
    }

    private fun displayQuestion() {
        if (currentQuestionIndex < totalQuestions) {
            val q = questionList[currentQuestionIndex]
            tvQuestionNumber.text = "Soal ${currentQuestionIndex + 1}/$totalQuestions"
            tvQuestionText.text = q.text
            rbA.text = q.options[0]
            rbB.text = q.options[1]
            rbC.text = q.options[2]
            rbD.text = q.options[3]
            radioGroup.clearCheck()
            btnSubmit.text = if (currentQuestionIndex == totalQuestions - 1) "Selesai" else "Lanjut"
        }
    }

    private fun checkAnswer() {
        val selectedId = radioGroup.checkedRadioButtonId
        if (selectedId == -1) {
            Toast.makeText(this, "Pilih jawaban dulu!", Toast.LENGTH_SHORT).show()
            return
        }
        val selectedRb = findViewById<RadioButton>(selectedId)
        val answer = selectedRb.text.toString()
        val correctAnswer = questionList[currentQuestionIndex].correctAnswer

        if (answer.equals(correctAnswer, ignoreCase = true)) {
            score += 20
        }

        currentQuestionIndex++
        if (currentQuestionIndex < totalQuestions) {
            displayQuestion()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        val passed = score >= 80
        val title = if (passed) "Lulus!" else "Belum Lulus"
        val msg = "Skor Anda: $score.\n(Min 80 untuk klaim reward)"

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(msg)
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ ->
                val intent = Intent()
                intent.putExtra("IS_PASSED", passed)
                intent.putExtra("SCORE", score)
                setResult(RESULT_OK, intent)
                finish()
            }
            .show()
    }
}
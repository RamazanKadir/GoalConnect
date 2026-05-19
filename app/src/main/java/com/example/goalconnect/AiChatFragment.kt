package com.example.goalconnect

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.launch

class AiChatFragment : Fragment() {

    data class AiMessage(
        val text: String,
        val isUser: Boolean
    )

    companion object {
        private val messages = mutableListOf<AiMessage>()
    }

    private lateinit var chatMessagesContainer: LinearLayout
    private lateinit var chatScrollView: ScrollView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button
    private lateinit var welcomeContainer: LinearLayout

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel("gemini-3-flash-preview")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_ai_chat, container, false)

        chatMessagesContainer = view.findViewById(R.id.chatMessagesContainer)
        chatScrollView = view.findViewById(R.id.chatScrollView)
        etMessage = view.findViewById(R.id.etMessage)
        btnSend = view.findViewById(R.id.btnSend)
        welcomeContainer = view.findViewById(R.id.welcomeContainer)

        restoreMessages()

        etMessage.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                welcomeContainer.visibility = View.GONE
                scrollToBottom()
            }
        }

        btnSend.setOnClickListener {
            sendMessage()
        }

        etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }

        return view
    }

    private fun sendMessage() {
        val message = etMessage.text.toString().trim()
        if (message.isEmpty()) return

        welcomeContainer.visibility = View.GONE
        chatMessagesContainer.gravity = Gravity.NO_GRAVITY

        addMessage(message, true)
        messages.add(AiMessage(message, true))

        etMessage.text.clear()

        val loadingMessage = addMessage("Жауап жазылып жатыр...", false)
        btnSend.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val prompt = buildPrompt(message)
                val response = model.generateContent(prompt)
                val answer = response.text?.trim()

                val finalAnswer = if (answer.isNullOrEmpty()) {
                    "Кешіріңіз, жауап ала алмадым. Қайтадан сұрап көріңіз."
                } else {
                    answer
                }

                loadingMessage.text = finalAnswer
                messages.add(AiMessage(finalAnswer, false))
            } catch (e: Exception) {
                val errorText =
                    "Қазір AI жауап бере алмады. Интернетті немесе Firebase AI Logic баптауын тексеріңіз."

                loadingMessage.text = errorText
                messages.add(AiMessage(errorText, false))
            } finally {
                btnSend.isEnabled = true
                scrollToBottom()
            }
        }

        scrollToBottom()
    }

    private fun buildPrompt(userMessage: String): String {
        return """
            Сен GoalConnect мобильді қосымшасының AI көмекшісісің.

            GoalConnect — әуесқой футбол матчтарын ұйымдастыруға арналған мобильді қосымша.
            Қолданушылар матчтарды көре алады, матчқа қосыла алады, өз матчтарын ұйымдастыра алады,
            Fixtures бөлімінен өз ойындарын көре алады және профиль ақпараттарын басқара алады.

            Сенің міндетің:
            - футбол туралы сұрақтарға жауап беру;
            - әуесқой футболшыларға кеңес беру;
            - матчқа дайындық, позиция таңдау, тактика, 5v5/7v7 форматтары туралы түсіндіру;
            - GoalConnect қолданбасын қалай қолдану керегін түсіндіру;
            - жауапты қысқа, нақты, түсінікті беру.

            Маңызды ережелер:
            - Қазақша сұраса — қазақша жауап бер.
            - Орысша сұраса — орысша жауап бер.
            - Қауіпті медициналық кеңес берме. Жарақат болса, дәрігерге қаралу керек деп айт.
            - Нақты ауа райы, нақты жаңалық, нақты матч нәтижесі сияқты real-time ақпаратты білмесең,
              "қазір нақты тексере алмаймын" деп айт.
            - Өзіңді ChatGPT деп емес, GoalConnect AI көмекшісі деп таныстыр.
            - Жауапты тым ұзақ қылма. 3–6 сөйлем жеткілікті.

            Қолданушы сұрағы:
            $userMessage
        """.trimIndent()
    }

    private fun addMessage(text: String, isUser: Boolean): TextView {
        val messageView = TextView(requireContext())
        messageView.text = text
        messageView.textSize = 15f
        messageView.setPadding(28, 18, 28, 18)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(0, 10, 0, 10)

        if (isUser) {
            messageView.setTextColor(Color.WHITE)
            messageView.setBackgroundColor(Color.parseColor("#0B8F64"))
            params.gravity = Gravity.END
        } else {
            messageView.setTextColor(Color.parseColor("#111827"))
            messageView.setBackgroundColor(Color.WHITE)
            params.gravity = Gravity.START
        }

        messageView.layoutParams = params
        chatMessagesContainer.addView(messageView)

        return messageView
    }

    private fun restoreMessages() {
        chatMessagesContainer.removeAllViews()

        if (messages.isEmpty()) {
            welcomeContainer.visibility = View.VISIBLE
            chatMessagesContainer.gravity = Gravity.CENTER
            return
        }

        welcomeContainer.visibility = View.GONE
        chatMessagesContainer.gravity = Gravity.NO_GRAVITY

        messages.forEach { message ->
            addMessage(message.text, message.isUser)
        }

        scrollToBottom()
    }

    private fun scrollToBottom() {
        chatScrollView.post {
            chatScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }
}
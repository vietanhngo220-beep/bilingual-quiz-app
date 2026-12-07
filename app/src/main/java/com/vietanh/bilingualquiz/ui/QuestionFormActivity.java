package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.Question;

import java.util.List;

public class QuestionFormActivity extends Activity {
    private QuestionRepository repository;
    private int editQuestionId = -1;

    private EditText idInput, gradeInput, subjectInput, qViInput, qEnInput;
    private EditText opt1Input, opt2Input, opt3Input, opt4Input;
    private EditText correctIndexInput, expInput;
    private CheckBox hiddenCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new QuestionRepository(this);

        editQuestionId = getIntent().getIntExtra("questionId", -1);

        boolean vi = LanguageSettings.isVietnamese(this);
        boolean isEdit = editQuestionId != -1;
        String title = isEdit ? (vi ? "Sửa câu hỏi" : "Edit Question") : (vi ? "Thêm câu hỏi mới" : "Add New Question");

        LinearLayout screen = AppUi.screen(this, title, true);

        idInput = addField(screen, vi ? "ID (số nguyên dương):" : "ID (positive integer):", InputType.TYPE_CLASS_NUMBER);
        gradeInput = addField(screen, vi ? "Khối lớp (1 - 12):" : "Grade (1 - 12):", InputType.TYPE_CLASS_NUMBER);
        subjectInput = addField(screen, vi ? "Môn học / Chủ đề:" : "Subject / Topic:", InputType.TYPE_CLASS_TEXT);
        qViInput = addField(screen, vi ? "Nội dung câu hỏi (VI):" : "Question (VI):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        qEnInput = addField(screen, vi ? "Nội dung câu hỏi (EN):" : "Question (EN):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        AppUi.add(screen, AppUi.text(this, vi ? "4 Lựa chọn (Định dạng: 'Tiếng Việt / English'):" : "4 Options (Format: 'Vietnamese / English'):", 15, AppUi.BLUE, true), 12);
        opt1Input = addField(screen, "Option 0:", InputType.TYPE_CLASS_TEXT);
        opt2Input = addField(screen, "Option 1:", InputType.TYPE_CLASS_TEXT);
        opt3Input = addField(screen, "Option 2:", InputType.TYPE_CLASS_TEXT);
        opt4Input = addField(screen, "Option 3:", InputType.TYPE_CLASS_TEXT);

        correctIndexInput = addField(screen, vi ? "Đáp án đúng (Index 0, 1, 2 hoặc 3):" : "Correct Index (0, 1, 2 or 3):", InputType.TYPE_CLASS_NUMBER);
        expInput = addField(screen, vi ? "Giải thích ('Giải thích VI / Explanation EN'):" : "Explanation ('VI / EN'):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        hiddenCheck = new CheckBox(this);
        hiddenCheck.setText(vi ? "Ẩn câu hỏi (Hidden)" : "Hide Question");
        hiddenCheck.setTextColor(AppUi.TEXT);
        AppUi.add(screen, hiddenCheck, 12);

        if (isEdit) {
            loadQuestionData(editQuestionId);
        } else {
            idInput.setText(String.valueOf(repository.getNextAvailableId()));
            gradeInput.setText("8");
            subjectInput.setText("Programming");
            correctIndexInput.setText("0");
        }

        Button saveBtn = AppUi.button(this, vi ? "Lưu câu hỏi" : "Save Question", true);
        saveBtn.setOnClickListener(v -> saveQuestion());
        AppUi.add(screen, saveBtn, 24);
    }

    private EditText addField(LinearLayout parent, String label, int inputType) {
        AppUi.add(parent, AppUi.text(this, label, 14, AppUi.MUTED, false), 8);
        EditText editText = new EditText(this);
        editText.setInputType(inputType);
        editText.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12));
        editText.setBackground(AppUi.background(this, AppUi.SURFACE, 12));
        AppUi.add(parent, editText, 4);
        return editText;
    }

    private void loadQuestionData(int id) {
        List<Question> list = repository.getAllQuestions(0);
        for (Question q : list) {
            if (q.id == id) {
                idInput.setText(String.valueOf(q.id));
                idInput.setEnabled(false);
                gradeInput.setText(String.valueOf(q.grade));
                subjectInput.setText(q.subject != null ? q.subject : "");
                qViInput.setText(q.questionVi != null ? q.questionVi : "");
                qEnInput.setText(q.questionEn != null ? q.questionEn : "");
                if (q.options != null && q.options.length >= 4) {
                    opt1Input.setText(q.options[0]);
                    opt2Input.setText(q.options[1]);
                    opt3Input.setText(q.options[2]);
                    opt4Input.setText(q.options[3]);
                }
                correctIndexInput.setText(String.valueOf(q.correctIndex));
                expInput.setText(q.explanation != null ? q.explanation : "");
                hiddenCheck.setChecked(q.isHidden);
                break;
            }
        }
    }

    private void saveQuestion() {
        boolean vi = LanguageSettings.isVietnamese(this);
        try {
            int id = Integer.parseInt(idInput.getText().toString().trim());
            int grade = Integer.parseInt(gradeInput.getText().toString().trim());
            String subject = subjectInput.getText().toString().trim();
            String qVi = qViInput.getText().toString().trim();
            String qEn = qEnInput.getText().toString().trim();
            String o1 = opt1Input.getText().toString().trim();
            String o2 = opt2Input.getText().toString().trim();
            String o3 = opt3Input.getText().toString().trim();
            String o4 = opt4Input.getText().toString().trim();
            int correctIndex = Integer.parseInt(correctIndexInput.getText().toString().trim());
            String exp = expInput.getText().toString().trim();
            boolean isHidden = hiddenCheck.isChecked();

            if (grade < 1 || grade > 12) {
                Toast.makeText(this, vi ? "Khối lớp phải từ 1 đến 12." : "Grade must be between 1 and 12.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (qVi.isEmpty() || qEn.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập đầy đủ nội dung câu hỏi và môn học." : "Please fill in subject and question text.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (o1.isEmpty() || o2.isEmpty() || o3.isEmpty() || o4.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập đủ 4 lựa chọn." : "Please enter all 4 options.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!o1.contains("/") || !o2.contains("/") || !o3.contains("/") || !o4.contains("/")) {
                Toast.makeText(this, vi ? "Các lựa chọn phải theo định dạng 'Tiếng Việt / English'." : "Options must follow 'Vietnamese / English' format.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                Toast.makeText(this, vi ? "Đáp án đúng phải từ 0 đến 3." : "Correct index must be 0..3.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (exp.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập phần giải thích." : "Please enter explanation.", Toast.LENGTH_SHORT).show();
                return;
            }

            Question q = new Question(id, grade, subject, qVi, qEn, new String[]{o1, o2, o3, o4}, correctIndex, exp, isHidden);

            boolean success;
            if (editQuestionId != -1) {
                success = repository.updateQuestion(q);
            } else {
                success = repository.insertQuestion(q);
            }

            if (success) {
                Toast.makeText(this, vi ? "Lưu câu hỏi thành công!" : "Question saved successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, vi ? "Lỗi: ID có thể đã tồn tại." : "Error: ID may already exist.", Toast.LENGTH_SHORT).show();
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, vi ? "Vui lòng nhập số hợp lệ cho ID, Lớp và Đáp án đúng." : "Please enter valid numbers for ID, Grade, and Correct Index.", Toast.LENGTH_SHORT).show();
        }
    }
}

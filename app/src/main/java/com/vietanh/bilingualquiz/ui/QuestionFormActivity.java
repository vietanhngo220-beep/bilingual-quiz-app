package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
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
    private String selectedDifficulty = "medium";

    private EditText idInput, gradeInput, subjectInput, qViInput, qEnInput;
    private EditText optVi1, optVi2, optVi3, optVi4;
    private EditText optEn1, optEn2, optEn3, optEn4;
    private EditText correctIndexInput, expViInput, expEnInput;
    private CheckBox hiddenCheck;
    private Button easyBtn, medBtn, hardBtn;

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

        // Chọn độ khó
        AppUi.add(screen, AppUi.text(this, vi ? "Độ khó:" : "Difficulty:", 14, AppUi.MUTED, false), 8);
        LinearLayout diffRow = new LinearLayout(this);
        diffRow.setOrientation(LinearLayout.HORIZONTAL);
        easyBtn = createDiffButton(vi ? "Dễ" : "Easy", "easy");
        medBtn = createDiffButton(vi ? "Trung bình" : "Medium", "medium");
        hardBtn = createDiffButton(vi ? "Khó" : "Hard", "hard");
        addEqual(diffRow, easyBtn);
        addEqual(diffRow, medBtn);
        addEqual(diffRow, hardBtn);
        AppUi.add(screen, diffRow, 4);

        qViInput = addField(screen, vi ? "Nội dung câu hỏi (VI):" : "Question (VI):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        qEnInput = addField(screen, vi ? "Nội dung câu hỏi (EN):" : "Question (EN):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        AppUi.add(screen, AppUi.text(this, vi ? "4 Lựa chọn Tiếng Việt (A, B, C, D):" : "4 Vietnamese Options (A, B, C, D):", 15, AppUi.BLUE, true), 12);
        optVi1 = addField(screen, vi ? "Đáp án A (VI):" : "Option A (VI):", InputType.TYPE_CLASS_TEXT);
        optVi2 = addField(screen, vi ? "Đáp án B (VI):" : "Option B (VI):", InputType.TYPE_CLASS_TEXT);
        optVi3 = addField(screen, vi ? "Đáp án C (VI):" : "Option C (VI):", InputType.TYPE_CLASS_TEXT);
        optVi4 = addField(screen, vi ? "Đáp án D (VI):" : "Option D (VI):", InputType.TYPE_CLASS_TEXT);

        AppUi.add(screen, AppUi.text(this, vi ? "4 Lựa chọn Tiếng Anh (A, B, C, D):" : "4 English Options (A, B, C, D):", 15, AppUi.BLUE, true), 12);
        optEn1 = addField(screen, vi ? "Đáp án A (EN):" : "Option A (EN):", InputType.TYPE_CLASS_TEXT);
        optEn2 = addField(screen, vi ? "Đáp án B (EN):" : "Option B (EN):", InputType.TYPE_CLASS_TEXT);
        optEn3 = addField(screen, vi ? "Đáp án C (EN):" : "Option C (EN):", InputType.TYPE_CLASS_TEXT);
        optEn4 = addField(screen, vi ? "Đáp án D (EN):" : "Option D (EN):", InputType.TYPE_CLASS_TEXT);

        correctIndexInput = addField(screen, vi ? "Đáp án đúng (Index 0, 1, 2 hoặc 3):" : "Correct Index (0, 1, 2 or 3):", InputType.TYPE_CLASS_NUMBER);
        expViInput = addField(screen, vi ? "Giải thích (VI):" : "Explanation (VI):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        expEnInput = addField(screen, vi ? "Giải thích (EN):" : "Explanation (EN):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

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
            selectedDifficulty = "medium";
        }
        refreshDifficultyButtons();

        Button saveBtn = AppUi.button(this, vi ? "Lưu câu hỏi" : "Save Question", true);
        saveBtn.setOnClickListener(v -> saveQuestion());
        AppUi.add(screen, saveBtn, 24);
    }

    private Button createDiffButton(String label, String value) {
        Button btn = AppUi.button(this, label, false);
        btn.setTextSize(13);
        btn.setOnClickListener(v -> {
            selectedDifficulty = value;
            refreshDifficultyButtons();
        });
        return btn;
    }

    private void refreshDifficultyButtons() {
        styleDiffButton(easyBtn, "easy".equals(selectedDifficulty));
        styleDiffButton(medBtn, "medium".equals(selectedDifficulty));
        styleDiffButton(hardBtn, "hard".equals(selectedDifficulty));
    }

    private void styleDiffButton(Button btn, boolean active) {
        btn.setBackground(AppUi.background(this, active ? AppUi.BLUE : AppUi.LIGHT_BLUE, 12));
        btn.setTextColor(active ? android.graphics.Color.WHITE : AppUi.TEXT);
    }

    private void addEqual(LinearLayout row, Button btn) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        int margin = AppUi.dp(this, 3);
        params.setMargins(margin, 0, margin, 0);
        row.addView(btn, params);
    }

    private EditText addField(LinearLayout parent, String label, int inputType) {
        AppUi.add(parent, AppUi.text(this, label, 14, AppUi.MUTED, false), 8);
        EditText editText = new EditText(this);
        editText.setInputType(inputType);
        editText.setTextColor(AppUi.TEXT);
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
                selectedDifficulty = Question.normalizeDifficulty(q.difficulty);
                qViInput.setText(q.questionVi != null ? q.questionVi : "");
                qEnInput.setText(q.questionEn != null ? q.questionEn : "");
                if (q.optionsVi != null && q.optionsVi.length >= 4) {
                    optVi1.setText(q.optionsVi[0]);
                    optVi2.setText(q.optionsVi[1]);
                    optVi3.setText(q.optionsVi[2]);
                    optVi4.setText(q.optionsVi[3]);
                }
                if (q.optionsEn != null && q.optionsEn.length >= 4) {
                    optEn1.setText(q.optionsEn[0]);
                    optEn2.setText(q.optionsEn[1]);
                    optEn3.setText(q.optionsEn[2]);
                    optEn4.setText(q.optionsEn[3]);
                }
                correctIndexInput.setText(String.valueOf(q.correctIndex));
                expViInput.setText(q.explanationVi != null ? q.explanationVi : "");
                expEnInput.setText(q.explanationEn != null ? q.explanationEn : "");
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

            String oVi1 = optVi1.getText().toString().trim();
            String oVi2 = optVi2.getText().toString().trim();
            String oVi3 = optVi3.getText().toString().trim();
            String oVi4 = optVi4.getText().toString().trim();

            String oEn1 = optEn1.getText().toString().trim();
            String oEn2 = optEn2.getText().toString().trim();
            String oEn3 = optEn3.getText().toString().trim();
            String oEn4 = optEn4.getText().toString().trim();

            int correctIndex = Integer.parseInt(correctIndexInput.getText().toString().trim());
            String expVi = expViInput.getText().toString().trim();
            String expEn = expEnInput.getText().toString().trim();
            boolean isHidden = hiddenCheck.isChecked();

            if (grade < 1 || grade > 12) {
                Toast.makeText(this, vi ? "Khối lớp phải từ 1 đến 12." : "Grade must be between 1 and 12.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (qVi.isEmpty() || qEn.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập đầy đủ nội dung câu hỏi và môn học." : "Please fill in subject and question text.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (oVi1.isEmpty() || oVi2.isEmpty() || oVi3.isEmpty() || oVi4.isEmpty() ||
                    oEn1.isEmpty() || oEn2.isEmpty() || oEn3.isEmpty() || oEn4.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập đủ 4 lựa chọn tiếng Việt và tiếng Anh." : "Please enter all 4 options for both VI and EN.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                Toast.makeText(this, vi ? "Đáp án đúng phải từ 0 đến 3." : "Correct index must be 0..3.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (expVi.isEmpty() || expEn.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập phần giải thích tiếng Việt và tiếng Anh." : "Please enter explanation for both VI and EN.", Toast.LENGTH_SHORT).show();
                return;
            }

            Question q = new Question(id, grade, subject, qVi, qEn,
                    new String[]{oVi1, oVi2, oVi3, oVi4},
                    new String[]{oEn1, oEn2, oEn3, oEn4},
                    correctIndex, expVi, expEn, selectedDifficulty, isHidden);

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

package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.SqlValidationRequest;
import com.example.financialnl2sql.model.SqlValidationResponse;
import com.example.financialnl2sql.model.SqlValidationResult;
import com.example.financialnl2sql.service.SqlValidator;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * L5 教學用 SQL validation controller。
 *
 * <p>這個 endpoint 只檢查 SQL，不執行 SQL。它的目的不是讓使用者任意查資料，
 * 而是讓學生可以用 Postman 直接觀察 validator 的安全規則。</p>
 */
@RestController
@RequestMapping(value = "/api/sql", produces = "application/json;charset=UTF-8")
public class SqlValidationController {

    private final SqlValidator sqlValidator;

    public SqlValidationController(SqlValidator sqlValidator) {
        this.sqlValidator = sqlValidator;
    }

    /**
     * 驗證一段 SQL 是否符合 L5 安全規則。
     *
     * <p>注意：這裡不會呼叫 QueryExecutionService，所以即使 SQL 是安全的，
     * 也只會回傳 safe=true，不會真的查資料。</p>
     */
    @PostMapping("/validate")
    public SqlValidationResponse validate(@RequestBody SqlValidationRequest request) {
        SqlValidationResult result = sqlValidator.validate(request.sql());
        return new SqlValidationResponse("L5", result.safe(), result.reason());
    }
}

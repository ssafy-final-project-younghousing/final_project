package com.youthhousing.lease.persistence;

import com.youthhousing.lease.domain.CheckType;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** move_in_check 테이블 한 행 (조회에 필요한 컬럼만) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MoveInCheckRow {
    private CheckType checkType;
    private LocalDate confirmedDate;
}

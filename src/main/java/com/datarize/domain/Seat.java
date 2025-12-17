package com.datarize.domain;

import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "seat")
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "row_no", nullable = false)
    private int rowNo;

    @Column(name = "col_no", nullable = false)
    private int colNo;

    @Column(name = "grade", nullable = false)
    @Enumerated(EnumType.STRING)
    private SeatGrade grade;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private SeatType type;

    protected Seat() {
    }

    public Seat(int rowNo, int colNo, SeatGrade grade, SeatType type) {
        this.rowNo = rowNo;
        this.colNo = colNo;
        this.grade = grade;
        this.type = type;
    }

    public boolean isCouple() {
        return type == SeatType.COUPLE;
    }

    public Long getId() {
        return id;
    }

    public int getRowNo() {
        return rowNo;
    }

    public int getColNo() {
        return colNo;
    }

    public SeatGrade getGrade() {
        return grade;
    }

    public SeatType getType() {
        return type;
    }
}

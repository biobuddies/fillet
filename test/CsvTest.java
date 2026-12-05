package es.biobuddi.fillet;

import java.util.List;
import java.util.Map;

class CsvTest {

    public static void main(String[] arguments) {
        assert Csv.parse("").equals(List.of());
        assert Csv.parse(
            "﻿Street,Number,Names,Notes\r\n" +
                "Glen Burnie Dr,2909,Jessica & Christopher Covington,\"Quote \"\"hi\"\", comma\nnewline\"\r\n" +
                ",,,\r\n" +
                "Augusta Ct,2905,James II & Courtney Turner"
        ).equals(
            List.of(
                Map.of(
                    "Street",
                    "Glen Burnie Dr",
                    "Number",
                    "2909",
                    "Names",
                    "Jessica & Christopher Covington",
                    "Notes",
                    "Quote \"hi\", comma\nnewline"
                ),
                Map.of(
                    "Street",
                    "Augusta Ct",
                    "Number",
                    "2905",
                    "Names",
                    "James II & Courtney Turner"
                )
            )
        );
    }
}

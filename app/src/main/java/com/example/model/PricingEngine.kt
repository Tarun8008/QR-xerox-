package com.example.model

import kotlin.math.ceil
import kotlin.math.roundToInt

object PricingEngine {

    /**
     * Parses page range text like "1-5, 8, 10-12" into a valid distinct count
     * bounded by [totalPages]. Empty/blank means all pages.
     */
    fun parseSelectedPageCount(rangeInput: String, totalPages: Int): Int {
        if (totalPages <= 0) return 0
        val clean = rangeInput.trim()
        if (clean.isEmpty()) return totalPages

        val selected = mutableSetOf<Int>()
        val parts = clean.split(",")
        for (rawPart in parts) {
            val part = rawPart.trim()
            if (part.isEmpty()) continue
            if (part.contains("-")) {
                val bounds = part.split("-").map { it.trim().toIntOrNull() }
                if (bounds.size == 2 && bounds[0] != null && bounds[1] != null) {
                    val start = bounds[0]!!.coerceIn(1, totalPages)
                    val end = bounds[1]!!.coerceIn(1, totalPages)
                    if (start <= end) {
                        for (p in start..end) selected.add(p)
                    } else {
                        for (p in end..start) selected.add(p)
                    }
                }
            } else {
                val page = part.toIntOrNull()
                if (page != null && page in 1..totalPages) {
                    selected.add(page)
                }
            }
        }
        return if (selected.isEmpty()) totalPages else selected.size
    }

    /**
     * Calculates exact printing cost distinguishing printable pages from physical sheets.
     */
    fun calculate(
        shop: Shop,
        documents: List<UploadedDocument>,
        colorMode: ColorMode,
        printSides: PrintSides,
        paperSize: PaperSize,
        stapling: Boolean,
        spiralBinding: Boolean,
        lamination: Boolean
    ): PriceBreakdown {
        val paperMultiplier = when (paperSize) {
            PaperSize.A4 -> 1.0
            PaperSize.A3 -> shop.a3Multiplier.coerceAtLeast(1.0)
            PaperSize.LEGAL -> shop.legalMultiplier.coerceAtLeast(1.0)
        }

        var totalRawPages = 0
        var totalPrintablePages = 0
        var totalPhysicalSheets = 0
        var basePrintingSubtotal = 0.0

        val lines = documents.map { doc ->
            val selectedPages = parseSelectedPageCount(doc.pageRangeInput, doc.totalPageCount)
            val copies = doc.copies.coerceIn(1, 500)
            val printablePages = selectedPages * copies
            val physicalSheets = if (printSides == PrintSides.DOUBLE) {
                ceil(selectedPages / 2.0).toInt() * copies
            } else {
                printablePages
            }

            val unitRate = when (colorMode) {
                ColorMode.BW -> if (printSides == PrintSides.DOUBLE) shop.bwDoubleRate else shop.bwSingleRate
                ColorMode.COLOR -> if (printSides == PrintSides.DOUBLE) shop.colorDoubleRate else shop.colorSingleRate
            }

            val billableUnits = if (printSides == PrintSides.DOUBLE) physicalSheets else printablePages
            val lineCost = billableUnits * unitRate * paperMultiplier

            totalRawPages += doc.totalPageCount
            totalPrintablePages += printablePages
            totalPhysicalSheets += physicalSheets
            basePrintingSubtotal += lineCost

            DocumentPriceLine(
                document = doc,
                selectedPages = selectedPages,
                copies = copies,
                printablePages = printablePages,
                physicalSheets = physicalSheets,
                printingCost = lineCost
            )
        }

        val staplingFee = if (stapling && documents.isNotEmpty()) shop.staplingRate * documents.size else 0.0
        val spiralFee = if (spiralBinding && documents.isNotEmpty()) shop.spiralBindingRate * documents.size else 0.0
        val laminationFee = if (lamination && documents.isNotEmpty()) shop.laminationRate * totalPhysicalSheets else 0.0

        val total = basePrintingSubtotal + staplingFee + spiralFee + laminationFee
        val roundedTotal = (total * 100.0).roundToInt() / 100.0

        return PriceBreakdown(
            lines = lines,
            totalRawPages = totalRawPages,
            totalPrintablePages = totalPrintablePages,
            totalPhysicalSheets = totalPhysicalSheets,
            basePrintingSubtotal = (basePrintingSubtotal * 100.0).roundToInt() / 100.0,
            paperSizeMultiplier = paperMultiplier,
            staplingFee = staplingFee,
            spiralBindingFee = spiralFee,
            laminationFee = laminationFee,
            estimatedTotal = roundedTotal
        )
    }

    fun formatInr(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            "₹${amount.toInt()}"
        } else {
            "₹${"%.2f".format(amount)}"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${"%.1f".format(kb)} KB"
        val mb = kb / 1024.0
        return "${"%.2f".format(mb)} MB"
    }
}

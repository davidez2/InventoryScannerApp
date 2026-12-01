import os
import sys

def detect_delimiter(first_line: str) -> str:
    comma_count = 0
    semicolon_count = 0
    in_quotes = False
    for ch in first_line:
        if ch == '"':
            in_quotes = not in_quotes
        elif ch == ',' and not in_quotes:
            comma_count += 1
        elif ch == ';' and not in_quotes:
            semicolon_count += 1
    return ';' if semicolon_count > comma_count else ','

def parse_csv(file_path: str):
    with open(file_path, 'rb') as f:
        content = f.read()
    
    # Check BOM
    has_bom = content.startswith(b'\xef\xbb\xbf')
    if has_bom:
        content = content[3:]
    
    text = content.decode('utf-8')
    lines = [line.strip() for line in text.splitlines() if line.strip()]
    first_line = lines[0]
    delim = detect_delimiter(first_line)
    
    header = [col.strip() for col in first_line.split(delim)]
    rows = []
    for line in lines[1:]:
        parts = [col.strip() for col in line.split(delim)]
        while len(parts) < 6:
            parts.append("")
        rows.append(parts)
        
    return {
        'has_bom': has_bom,
        'delimiter': delim,
        'header': header,
        'row_count': len(rows),
        'rows': rows
    }

def export_csv(rows, target_path: str, delim=','):
    bom = b'\xef\xbb\xbf'
    schema = ["מחסן", "תאור מחסן", "תעודה", "תאור פריט", "טבוע", "כתובת"]
    header_line = delim.join(schema) + "\r\n"
    
    with open(target_path, 'wb') as f:
        f.write(bom)
        f.write(header_line.encode('utf-8'))
        for r in rows:
            line = delim.join(r) + "\r\n"
            f.write(line.encode('utf-8'))

def main():
    base_dir = r"C:\Users\davide\.gemini\antigravity\scratch\InventoryScannerApp\sample_data"
    
    # Test comma CSV
    comma_path = os.path.join(base_dir, "sample_inventory_comma.csv")
    r1 = parse_csv(comma_path)
    print(f"[TEST 1] Comma file: delimiter='{r1['delimiter']}', rows={r1['row_count']}")
    assert r1['delimiter'] == ',', f"Expected comma but got {r1['delimiter']}"
    assert r1['row_count'] == 10, f"Expected 10 rows but got {r1['row_count']}"
    
    # Test semicolon CSV
    semi_path = os.path.join(base_dir, "sample_inventory_semicolon.csv")
    r2 = parse_csv(semi_path)
    print(f"[TEST 2] Semicolon file: delimiter='{r2['delimiter']}', rows={r2['row_count']}")
    assert r2['delimiter'] == ';', f"Expected semicolon but got {r2['delimiter']}"
    assert r2['row_count'] == 5, f"Expected 5 rows but got {r2['row_count']}"
    
    # Test update and export
    rows = r1['rows']
    # Simulate scanning barcodes into column index 4 (טבוע)
    rows[0][4] = "SN-LENOVO-001"
    rows[1][4] = "SN-DELL-4K-002"
    
    export_path = os.path.join(base_dir, "test_exported_inventory.csv")
    export_csv(rows, export_path, delim=',')
    print(f"[TEST 3] Exported updated CSV to {export_path}")
    
    # Verify exported file
    with open(export_path, 'rb') as f:
        exported_bytes = f.read()
    assert exported_bytes.startswith(b'\xef\xbb\xbf'), "Exported file missing UTF-8 BOM"
    
    exported_text = exported_bytes[3:].decode('utf-8')
    assert "SN-LENOVO-001" in exported_text, "Missing updated barcode 1"
    assert "SN-DELL-4K-002" in exported_text, "Missing updated barcode 2"
    
    print("ALL TESTS PASSED SUCCESSFULLY! The CSV engine matches the exact required behavior.")

if __name__ == "__main__":
    main()

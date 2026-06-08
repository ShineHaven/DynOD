#!/bin/bash

script1="dynsod-gen.sh"
script2="gencsv.sh"
script3="dynsod-run.sh"

for script in $script1 $script2 $script3; do
    if [ -f "$script" ]; then
        if [ ! -x "$script" ]; then
            chmod +x "$script"
        fi
    else
        echo "Error: $script not found."
        exit 1
    fi
done

# 依次运行脚本
echo "Running $script1..."
./$script1
echo "$script1 completed."

# echo "Running $script2..."
# ./$script2
# echo "$script2 completed."

echo "Running $script3..."
./$script3
echo "$script3 completed."

# echo "Running $script4..."
# ./$script4
# echo "$script4 completed."

# echo "Running $script5..."
# ./$script5
# echo "$script5 completed."

# echo "Running $script3..."
# ./$script3
# echo "$script3 completed."

# echo "Running $script4..."
# ./$script4
# echo "$script4 completed."

# echo "Running $script5..."
# ./$script5
# echo "$script5 completed."

# echo "Running $script3..."
# ./$script3
# echo "$script3 completed."

# echo "Running $script4..."
# ./$script4
# echo "$script4 completed."

# echo "Running $script5..."
# ./$script5
# echo "$script5 completed."

echo "All scripts have been executed."
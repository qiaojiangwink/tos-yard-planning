/**
 * 堆场四方向标注系统
 * 
 * 方向枚举:
 * 0 = 上贝左排（默认）: 顶部显示贝位（1,3,5...），左侧显示排号（1,2,3...）
 * 1 = 上排左贝: 顶部显示排号，左侧显示贝位 
 * 2 = 上贝右到左: 顶部显示贝位但从右到左递增，左侧显示排号
 * 3 = 上排倒序左贝: 顶部显示排号但从右到左递增，左侧显示贝位
 */

export const YARD_ORIENTATIONS = {
  TOP_BAY_LEFT_ROW: 0,    // 上贝左排
  TOP_ROW_LEFT_BAY: 1,    // 上排左贝  
  TOP_BAY_RIGHT_LEFT: 2,  // 上贝右到左
  TOP_ROW_RIGHT_LEFT: 3   // 上排倒序左贝
}

/**
 * 根据方向获取贝位号码数组
 * @param {Object} yard - 堆场信息 {rows, cols}
 * @param {number} orientation - 方向 0-3
 * @returns {Array} 贝位号码数组
 */
export function getBayNumbers(yard, orientation = 0) {
  if (!yard) return []
  
  const { rows = 0, cols = 0 } = yard
  const oddCols = Math.ceil(cols / 2)
  
  let bayCount
  let isReversed = false
  
  switch (orientation) {
    case YARD_ORIENTATIONS.TOP_BAY_LEFT_ROW: // 0: 上贝左排
      bayCount = oddCols
      break
    case YARD_ORIENTATIONS.TOP_ROW_LEFT_BAY: // 1: 上排左贝 - 显示的是排号，不是贝号
      bayCount = rows
      break
    case YARD_ORIENTATIONS.TOP_BAY_RIGHT_LEFT: // 2: 上贝右到左
      bayCount = oddCols
      isReversed = true
      break
    case YARD_ORIENTATIONS.TOP_ROW_RIGHT_LEFT: // 3: 上排倒序左贝 - 显示的是排号，不是贝号
      bayCount = rows
      isReversed = true
      break
    default:
      bayCount = oddCols
  }
  
  const numbers = []
  // 根据方向决定数字类型
  if (orientation === YARD_ORIENTATIONS.TOP_ROW_LEFT_BAY || orientation === YARD_ORIENTATIONS.TOP_ROW_RIGHT_LEFT) {
    // 显示排号：连续数字 1,2,3...
    for (let i = 1; i <= bayCount; i++) {
      numbers.push(i)
    }
  } else {
    // 显示贝位号：奇数 1,3,5,7...
    for (let i = 1; i <= bayCount; i++) {
      numbers.push(i * 2 - 1)
    }
  }
  
  return isReversed ? numbers.reverse() : numbers
}

/**
 * 根据方向获取排号数组
 * @param {Object} yard - 堆场信息 {rows, cols} 
 * @param {number} orientation - 方向 0-3
 * @returns {Array} 排号数组
 */
export function getRowNumbers(yard, orientation = 0) {
  if (!yard) return []
  
  const { rows = 0, cols = 0 } = yard
  const oddCols = Math.ceil(cols / 2)
  
  let rowCount
  let isReversed = false
  
  switch (orientation) {
    case YARD_ORIENTATIONS.TOP_BAY_LEFT_ROW: // 0: 上贝左排
      rowCount = rows
      break
    case YARD_ORIENTATIONS.TOP_ROW_LEFT_BAY: // 1: 上排左贝 - 显示的是贝号，不是排号
      rowCount = oddCols
      break
    case YARD_ORIENTATIONS.TOP_BAY_RIGHT_LEFT: // 2: 上贝右到左
      rowCount = rows
      break
    case YARD_ORIENTATIONS.TOP_ROW_RIGHT_LEFT: // 3: 上排倒序左贝 - 显示的是贝号，不是排号
      rowCount = oddCols
      break
    default:
      rowCount = rows
  }
  
  const numbers = []
  // 根据方向决定数字类型
  if (orientation === YARD_ORIENTATIONS.TOP_ROW_LEFT_BAY || orientation === YARD_ORIENTATIONS.TOP_ROW_RIGHT_LEFT) {
    // 显示贝位号：奇数 1,3,5,7...
    for (let i = 1; i <= rowCount; i++) {
      numbers.push(i * 2 - 1)
    }
  } else {
    // 显示排号：连续数字 1,2,3...
    for (let i = 1; i <= rowCount; i++) {
      numbers.push(i)
    }
  }
  
  return isReversed ? numbers.reverse() : numbers
}

/**
 * 根据方向获取网格配置
 * @param {Object} yard - 堆场信息 {rows, cols}
 * @param {number} orientation - 方向 0-3
 * @returns {Object} {cols, rows} - 网格列数和行数
 */
export function getGridConfig(yard, orientation = 0) {
  if (!yard) return { cols: 1, rows: 1 }
  
  const { rows: baseRows = 0, cols = 0 } = yard
  const oddCols = Math.ceil(cols / 2)
  
  switch (orientation) {
    case YARD_ORIENTATIONS.TOP_BAY_LEFT_ROW: // 0: 上贝左排
      return { cols: oddCols, rows: baseRows }
    case YARD_ORIENTATIONS.TOP_ROW_LEFT_BAY: // 1: 上排左贝
      return { cols: baseRows, rows: oddCols }
    case YARD_ORIENTATIONS.TOP_BAY_RIGHT_LEFT: // 2: 上贝右到左
      return { cols: oddCols, rows: baseRows }
    case YARD_ORIENTATIONS.TOP_ROW_RIGHT_LEFT: // 3: 上排倒序左贝
      return { cols: baseRows, rows: oddCols }
    default:
      return { cols: Math.max(1, oddCols), rows: Math.max(1, baseRows) }
  }
}

/**
 * 根据方向和网格坐标计算贝位和排号
 * @param {number} col - 网格列索引（0开始）
 * @param {number} row - 网格行索引（0开始）
 * @param {number} orientation - 方向 0-3
 * @param {Object} yard - 堆场信息 {rows, cols}
 * @returns {Object} {bayNumber, rowNumber} - 贝位号和排号
 */
export function calculateBayRow(col, row, orientation = 0, yard) {
  // col,row 为网格索引，需结合 yard 计算
  const totalCols = Math.max(0, Math.ceil((yard?.cols || 0) / 2)) // 网格列数（奇数贝位数）
  const totalRows = Math.max(0, yard?.rows || 0) // 网格行数（排数）

  let bayNumber, rowNumber
  switch (orientation) {
    case YARD_ORIENTATIONS.TOP_BAY_LEFT_ROW: // 0: 上贝左排
      bayNumber = (col + 1) * 2 - 1  // 奇数贝位：1,3,5...
      rowNumber = row + 1
      break
    case YARD_ORIENTATIONS.TOP_ROW_LEFT_BAY: // 1: 上排左贝
      bayNumber = (row + 1) * 2 - 1  // 奇数贝位：1,3,5...
      rowNumber = col + 1
      break
    case YARD_ORIENTATIONS.TOP_BAY_RIGHT_LEFT: // 2: 上贝右到左
      // 贝位从右往左递增：最后一列对应最小贝位
      bayNumber = (totalCols - col) * 2 - 1
      rowNumber = row + 1
      break
    case YARD_ORIENTATIONS.TOP_ROW_RIGHT_LEFT: // 3: 上排倒序左贝
      bayNumber = (row + 1) * 2 - 1  // 奇数贝位：1,3,5...
      // 排号从右往左（即列倒序）
      rowNumber = totalRows - col  // 修正：使用 totalRows 替代 totalCols
      break
    default:
      bayNumber = (col + 1) * 2 - 1
      rowNumber = row + 1
  }
  return { bayNumber, rowNumber }
}

export { getBayNumbers as getBayNumbersUtil, getRowNumbers as getRowNumbersUtil, getGridConfig as getGridConfigUtil }
/*
 * Copyright 2026 lll69
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lll69.analyze.v2;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;

public interface IAnalyzeThreadNative {
    /**
     * 获取项目数值数据
     *
     * @param out   写入数组
     * @param start 获取开始位置
     * @param end   获取结束之后位置
     */
    void copyItemNumbers(int start, int end, ArrayList<FileItem> out);

    /**
     * 获取项目
     *
     * @param start 获取开始位置
     * @param len   长度
     * @return 获取结果
     */
    FileItem[] copyItems(int start, int len);

    /**
     * 保存JSON
     *
     * @param writePath 写入JSON路径
     * @return 成功为null
     */
    Exception saveJson(String writePath);

    /**
     * 保存JSON
     *
     * @param out 写入JSON
     */
    void saveJson(OutputStream out) throws Exception;

    /**
     * @return 项目总数
     */
    int getCount();

    /**
     * @return 文件分隔符
     */
    char getSeparator();

    String getPath();

    boolean isStart();

    boolean isEnd();
}

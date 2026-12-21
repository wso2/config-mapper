/*
 * Copyright (c) 2026, WSO2 LLC. (https://www.wso2.com).
 *
 * WSO2 LLC. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package org.wso2.config.mapper;

import org.testng.annotations.Test;
import org.wso2.config.mapper.model.Context;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.fail;

/**
 * Tests for the conditions a validation rule can carry.
 */
public class ValidatorConditionTest {

    private static final String PORT_RULE = "{\"server.port\": [{\"if\": {\"server.port_enabled\": %s}, "
            + "\"regex\": \"\\\\A[0-9]{4}\\\\Z\", \"error_message\": \"port must be four digits\"}]}";

    @Test
    public void testNumericConditionEnforcesTheRule() throws Exception {

        // The rule file is JSON, so 1 is read as a Double, while the configuration carries the numeric type its
        // own parser produced. The condition names the same number either way.
        Context context = new Context();
        context.getTemplateData().put("server.port_enabled", 1L);
        context.getTemplateData().put("server.port", "abc");

        try {
            Validator.validate(context, writeRules(String.format(PORT_RULE, "1")));
            fail("A rule whose numeric condition matches the configuration should be enforced.");
        } catch (ConfigParserException e) {
            assertEquals(e.getMessage(), "port must be four digits");
        }
    }

    @Test
    public void testNumericConditionThatDoesNotMatchSkipsTheRule() throws Exception {

        Context context = new Context();
        context.getTemplateData().put("server.port_enabled", 0L);
        context.getTemplateData().put("server.port", "abc");

        Validator.validate(context, writeRules(String.format(PORT_RULE, "1")));
    }

    @Test
    public void testTextConditionEnforcesTheRule() throws Exception {

        String rules = "{\"user_store.properties.ConnectionURL\": [{\"if\": {\"user_store.type\": \"read_only_ldap\"},"
                + " \"regex\": \".+\", \"error_message\": \"Connection URL is required\"}]}";
        Context context = new Context();
        context.getTemplateData().put("user_store.type", "read_only_ldap");
        context.getTemplateData().put("user_store.properties.ConnectionURL", "");

        try {
            Validator.validate(context, writeRules(rules));
            fail("A rule whose text condition matches the configuration should be enforced.");
        } catch (ConfigParserException e) {
            assertEquals(e.getMessage(), "Connection URL is required");
        }
    }

    private static String writeRules(String rules) throws Exception {

        File ruleFile = File.createTempFile("validator", ".json");
        ruleFile.deleteOnExit();
        Files.write(ruleFile.toPath(), rules.getBytes(StandardCharsets.UTF_8));
        return ruleFile.getAbsolutePath();
    }
}
